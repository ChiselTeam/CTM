package io.github.chiselteam.ctm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.chiselteam.ctm.client.texture.AnimationStreamingReloadState;
import io.github.chiselteam.ctm.client.texture.AtlasTextureMetrics;
import io.github.chiselteam.ctm.client.texture.StreamedAnimationState;
import io.github.chiselteam.ctm.impl.texture.animation.AnimationFrameBounds;
import io.github.chiselteam.ctm.impl.texture.animation.AnimationFrameSlots;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$AnimatedTexture")
public class AnimatedTextureMixin {
    @Shadow @Final SpriteContents this$0;
    @Shadow @Final private boolean interpolateFrames;
    @Shadow @Final private List<?> frames;
    @Shadow @Final private IntList uniqueFrames;
    @Shadow @Final private int frameRowSize;

    @Inject(method = "createAnimationState", at = @At("HEAD"), require = 1, allow = 1)
    private void ctm$planStreaming(CallbackInfoReturnable<SpriteContents.AnimationState> callback,
                                   @Share("ctm$slots") LocalRef<AnimationFrameSlots> planned) {
        int slotCount = interpolateFrames ? 2 : 1;
        if (uniqueFrames.size() <= slotCount || !AnimationStreamingReloadState.shouldStreamDuringUpload(this$0.name())) {
            return;
        }

        int[] sequence = new int[frames.size()];
        var mipImages = this$0.byMipLevel;
        if (mipImages.length == 0) throw new IllegalStateException("Missing animation mip images for " + this$0.name());
        for (int position = 0; position < sequence.length; position++) {
            int sourceFrame = ((FrameInfoAccessor) frames.get(position)).ctm$getIndex();
            sequence[position] = sourceFrame;
            for (int mip = 0; mip < mipImages.length; mip++) {
                var image = mipImages[mip];
                if (image == null || !AnimationFrameBounds.fits(sourceFrame, frameRowSize, this$0.width(), this$0.height(),
                        mip, image.getWidth(), image.getHeight())) {
                    throw new IllegalStateException("Invalid animation frame " + sourceFrame + " at mip " + mip + " for " + this$0.name());
                }
            }
        }

        int[] initialFrames = new int[slotCount];
        uniqueFrames.getElements(0, initialFrames, 0, slotCount);
        planned.set(new AnimationFrameSlots(sequence, interpolateFrames, initialFrames));
    }

    @WrapOperation(
            method = "createAnimationState",
            at = @At(
                    value = "INVOKE",
                    target = "Lit/unimi/dsi/fastutil/ints/IntList;size()I",
                    remap = false
            ),
            require = 1,
            allow = 1
    )
    private int ctm$frameAllocationCount(IntList frames, Operation<Integer> original,
                                         @Share("ctm$slots") LocalRef<AnimationFrameSlots> planned) {
        int frameCount = original.call(frames);
        return planned.get() == null ? frameCount : Math.min(frameCount, interpolateFrames ? 2 : 1);
    }

    @Inject(method = "createAnimationState", at = @At("RETURN"), require = 1, allow = 1)
    private void ctm$attachFrameSlots(CallbackInfoReturnable<SpriteContents.AnimationState> callback,
                                      @Local Int2ObjectMap<GpuTextureView> frameTexturesByIndex,
                                      @Share("ctm$slots") LocalRef<AnimationFrameSlots> planned) {
        var slots = planned.get();
        var metrics = AtlasTextureMetrics.current();
        if (metrics != null) metrics.recordAnimation(this$0, uniqueFrames.size(), frameTexturesByIndex.size());
        if (slots == null) return;

        int slotCount = interpolateFrames ? 2 : 1;
        var state = callback.getReturnValue();

        try {
            if(frameTexturesByIndex.size() != slotCount) throw new IllegalStateException("Unexpected animation texture count for %s".formatted(this$0.name()));

            var slotViews = new GpuTextureView[slotCount];

            for(int c = 0; c < slotCount; c++) {
                int sourceFrame = uniqueFrames.getInt(c);
                var view = frameTexturesByIndex.get(sourceFrame);
                if (view == null || view.isClosed() || view.texture().isClosed()
                        || view.baseMipLevel() != 0 || view.mipLevels() != this$0.byMipLevel.length
                        || view.texture().getMipLevels() != this$0.byMipLevel.length
                        || (view.texture().usage() & GpuTexture.USAGE_COPY_DST) == 0
                        || slots.slotFor(sourceFrame) != c) {
                    throw new IllegalStateException("Invalid animation slot for frame " + sourceFrame + " of " + this$0.name());
                }
                slotViews[c] = view;
            }

            ((StreamedAnimationState) state).ctm$attachStreaming(slots, this$0, frameRowSize, slotViews);

        } catch (RuntimeException | Error fail) {
            try {
                state.close();
            } catch (RuntimeException | Error closeFailure) {
                fail.addSuppressed(closeFailure);
            }

            throw fail;
        }
    }
}
