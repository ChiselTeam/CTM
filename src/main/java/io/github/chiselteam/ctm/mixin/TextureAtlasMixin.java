package io.github.chiselteam.ctm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.chiselteam.ctm.client.texture.AnimationStreamingReloadState;
import io.github.chiselteam.ctm.client.texture.AtlasTextureMetrics;
import io.github.chiselteam.ctm.client.texture.BatchedAtlasUpload;
import io.github.chiselteam.ctm.client.texture.StreamedAnimationState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {

    @Shadow private List<SpriteContents.AnimationState> animatedTexturesStates;
    @Shadow private List<TextureAtlasSprite> sprites;
    @Shadow private int width;
    @Shadow private int height;
    @Shadow private GpuTextureView[] mipViews;
    @Shadow public abstract Identifier location();

    @Shadow
    private void uploadAnimationFrames() {
        throw new AssertionError();
    }

    @Unique private List<SpriteContents.AnimationState> ctm$streamedStates = List.of();
    @Unique private AtlasTextureMetrics ctm$metrics;

    @WrapMethod(method = "upload", require = 1, allow = 1)
    private void ctm$measureUpload(SpriteLoader.Preparations preparations, Operation<Void> original) {
        var policy = AnimationStreamingReloadState.currentUploadPolicy();
        if (policy == null || !policy.logTextureMetrics()) {
            original.call(preparations);
            return;
        }

        var metrics = new AtlasTextureMetrics(location());
        metrics.measure(() -> original.call(preparations));
        ctm$metrics = metrics;
    }

    @Inject(method = "uploadInitialContents()V", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void ctm$uploadStaticBatches(CallbackInfo callback) {
        var policy = AnimationStreamingReloadState.currentUploadPolicy();
        if (policy == null) return;

        if (policy.streaming().enabled()) {
            ctm$streamedStates = animatedTexturesStates.stream()
                    .filter(state -> ((StreamedAnimationState) state).ctm$hasStreaming()).toList();
        }

        int batchSize = policy.staticAtlasBatchSize();
        var metrics = AtlasTextureMetrics.current();
        if (batchSize == 0 && metrics == null) return;

        var staticSprites = sprites.stream().filter(sprite -> !sprite.contents().isAnimated()).toList();
        if (metrics != null) metrics.recordStatic(staticSprites.size(), batchSize, mipViews.length);
        if (batchSize > 0 && staticSprites.size() > batchSize) {
            BatchedAtlasUpload.upload(location(), staticSprites, batchSize, width, height, mipViews);
            uploadAnimationFrames();
            callback.cancel();
        }
    }

    @Inject(method = "uploadAnimationFrames()V", at = @At("HEAD"), require = 1, allow = 1)
    private void ctm$prepareStreamedFrames(CallbackInfo callback) {
        for (var state : ctm$streamedStates) {
            ((StreamedAnimationState) state).ctm$prepareStreaming();
        }
    }

    @Inject(method = "clearTextureData()V", at = @At("HEAD"), require = 1, allow = 1)
    private void ctm$closeStreamedStates(CallbackInfo callback) {
        for (var state : ctm$streamedStates) {
            if (((StreamedAnimationState) state).ctm$hasStreaming()) state.close();
        }
        ctm$streamedStates = List.of();
        if (ctm$metrics != null) {
            ctm$metrics.logRetired();
            ctm$metrics = null;
        }
    }
}
