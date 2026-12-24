package io.github.chiselteam.ctm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.chiselteam.ctm.client.texture.AtlasTextureMetrics;
import io.github.chiselteam.ctm.client.texture.StreamedAnimationState;
import io.github.chiselteam.ctm.impl.texture.animation.AnimationFrameSlots;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteContents.AnimationState.class)
public abstract class AnimationStateMixin implements StreamedAnimationState {
    @Shadow
    public abstract boolean needsToDraw();

    @Shadow
    private int frame;

    @Unique
    private AnimationFrameSlots ctm$frameSlots;
    @Unique
    private SpriteContents ctm$source;
    @Unique
    private int ctm$frameRowSize;
    @Unique
    private GpuTextureView[] ctm$slotViews;

    @Unique
    private AtlasTextureMetrics ctm$metrics;

    @Override
    public void ctm$attachStreaming(AnimationFrameSlots slots, SpriteContents source, int frameRowSize, GpuTextureView[] slotViews) {
        if (ctm$frameSlots != null) throw new IllegalStateException("Animation streaming is already attached for %s".formatted(source.name()));

        ctm$slotViews = slotViews.clone();
        ctm$source = source;
        ctm$frameRowSize = frameRowSize;
        ctm$frameSlots = slots;
        ctm$metrics = AtlasTextureMetrics.current();
    }

    @Override
    public void ctm$prepareStreaming() {
        if (ctm$frameSlots == null || !needsToDraw()) return;
        ctm$frameSlots.prepare(frame, this::ctm$uploadFrame);
    }

    @Override
    public boolean ctm$hasStreaming() {
        return ctm$frameSlots != null;
    }

    @Unique
    private void ctm$uploadFrame(int sourceFrame, int slot) {
        RenderSystem.assertOnRenderThread();

        var texture = ctm$slotViews[slot].texture();
        var mipImages = ctm$source.byMipLevel;

        if (mipImages.length != texture.getMipLevels()) throw new IllegalStateException("Animation source and slot have different mip counts for %s".formatted(ctm$source.name()));

        int frameWidth = ctm$source.width();
        int frameHeight = ctm$source.height();
        int sourceX = (sourceFrame % ctm$frameRowSize) * frameWidth;
        int sourceY = (sourceFrame / ctm$frameRowSize) * frameHeight;
        int arrayLayer = 0;
        int destinationX = 0;
        int destinationY = 0;

        var encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int mip = 0; mip < mipImages.length; mip++) {
            encoder.writeToTexture(texture, mipImages[mip], mip, arrayLayer, destinationX, destinationY, frameWidth >> mip, frameHeight >> mip, sourceX >> mip, sourceY >> mip);
        }
        if (ctm$metrics != null) ctm$metrics.recordFrameUpload(mipImages.length);
    }

    @WrapOperation(
            method = "drawToAtlas",
            at = @At(
                    value = "INVOKE",
                    target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;get(I)Ljava/lang/Object;",
                    remap = false
            ),
            require = 3,
            allow = 3
    )
    private Object ctm$getFrameView(Int2ObjectMap<GpuTextureView> frameTextures, int sourceFrame, Operation<Object> original) {
        if(ctm$frameSlots == null) return original.call(frameTextures, sourceFrame);
        int slot = ctm$frameSlots.slotFor(sourceFrame);
        return ctm$slotViews[slot];
    }

    @Inject(method = "close()V", at = @At("RETURN"), require = 1, allow = 1)
    private void ctm$clearStreamingReferences(CallbackInfo callback) {
        ctm$frameSlots = null;
        ctm$source = null;
        ctm$slotViews = null;
        ctm$metrics = null;
    }
}
