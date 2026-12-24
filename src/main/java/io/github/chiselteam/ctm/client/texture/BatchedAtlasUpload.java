package io.github.chiselteam.ctm.client.texture;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryUtil;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;

public final class BatchedAtlasUpload {
    private BatchedAtlasUpload() {}

    public static void upload(Identifier atlas, List<TextureAtlasSprite> sprites, int batchSize,
                              int width, int height, GpuTextureView[] mipViews) {
        RenderSystem.assertOnRenderThread();
        var device = RenderSystem.getDevice();
        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true);
        int spriteUboSize = Mth.roundToward(SpriteContents.UBO_SIZE, device.getUniformOffsetAlignment());
        forEachBatch(sprites, batchSize, batch ->
                uploadBatch(atlas, batch, width, height, mipViews, device, sampler, spriteUboSize));
    }

    static <T> void forEachBatch(List<T> items, int batchSize, Consumer<List<T>> upload) {
        if (batchSize < 0) throw new IllegalArgumentException("Negative atlas batch size");
        int limit = batchSize == 0 ? items.size() : batchSize;
        for (int start = 0; start < items.size();) {
            int end = start + Math.min(limit, items.size() - start);
            upload.accept(items.subList(start, end));
            start = end;
        }
    }

    private static void uploadBatch(Identifier atlas, List<TextureAtlasSprite> batch, int width, int height,
                                    GpuTextureView[] mipViews, GpuDevice device, GpuSampler sampler, int spriteUboSize) {
        int mipCount = mipViews.length;
        int uboBlockSize = Math.multiplyExact(spriteUboSize, mipCount);
        var buffer = MemoryUtil.memAlloc(Math.multiplyExact(batch.size(), uboBlockSize));
        try (var scratch = new ScratchTextures(batch.size())) {
            for (int index = 0; index < batch.size(); index++) {
                var sprite = batch.get(index);
                var contents = sprite.contents();
                sprite.uploadSpriteUbo(buffer, index * uboBlockSize, mipCount - 1, width, height, spriteUboSize);
                var texture = device.createTexture(() -> contents.name().toString(),
                        GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                        TextureFormat.RGBA8, contents.width(), contents.height(), 1, mipCount);
                scratch.textures[index] = texture;
                for (int mip = 0; mip < mipCount; mip++) {
                    sprite.uploadFirstFrame(texture, mip);
                }
                scratch.views[index] = device.createTextureView(texture);
            }

            try (GpuBuffer ubo = device.createBuffer(() -> "SpriteAnimationInfo", GpuBuffer.USAGE_UNIFORM, buffer)) {
                var encoder = device.createCommandEncoder();
                for (int mip = 0; mip < mipCount; mip++) {
                    try (var pass = encoder.createRenderPass(() -> "Animate " + atlas, mipViews[mip], OptionalInt.empty())) {
                        pass.setPipeline(RenderPipelines.ANIMATE_SPRITE_BLIT);
                        for (int index = 0; index < batch.size(); index++) {
                            pass.bindTexture("Sprite", scratch.views[index], sampler);
                            pass.setUniform("SpriteAnimationInfo",
                                    ubo.slice((long) index * uboBlockSize + (long) mip * spriteUboSize, SpriteContents.UBO_SIZE));
                            pass.draw(0, 6);
                        }
                    }
                }
            }
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }

    private static final class ScratchTextures implements AutoCloseable {
        private final GpuTexture[] textures;
        private final GpuTextureView[] views;

        private ScratchTextures(int size) {
            textures = new GpuTexture[size];
            views = new GpuTextureView[size];
        }

        @Override
        public void close() {
            Throwable failure = null;
            for (int index = 0; index < textures.length; index++) {
                try {
                    if (views[index] != null) views[index].close();
                } catch (RuntimeException | Error problem) {
                    if (failure == null) failure = problem;
                    else if (failure != problem) failure.addSuppressed(problem);
                }
                try {
                    if (textures[index] != null) textures[index].close();
                } catch (RuntimeException | Error problem) {
                    if (failure == null) failure = problem;
                    else if (failure != problem) failure.addSuppressed(problem);
                }
            }
            if (failure instanceof RuntimeException problem) throw problem;
            if (failure instanceof Error problem) throw problem;
        }
    }
}
