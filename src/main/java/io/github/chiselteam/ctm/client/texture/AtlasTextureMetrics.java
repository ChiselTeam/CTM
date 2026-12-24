package io.github.chiselteam.ctm.client.texture;

import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Locale;

public final class AtlasTextureMetrics {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ScopedValue<AtlasTextureMetrics> CURRENT = ScopedValue.newInstance();

    private final Identifier atlas;
    private final long start = System.nanoTime();
    private long originalFrames;
    private long retainedFrames;
    private long originalBytes;
    private long retainedBytes;
    private int streamedSprites;
    private int staticSprites;
    private int staticBatches;
    private int peakScratchTextures;
    private long peakScratchViews;
    private long frameUploads;
    private long mipWrites;
    private long uploadsAtReload;

    public AtlasTextureMetrics(Identifier atlas) {
        this.atlas = atlas;
    }

    public static @Nullable AtlasTextureMetrics current() {
        return CURRENT.isBound() ? CURRENT.get() : null;
    }

    public void measure(Runnable upload) {
        ScopedValue.where(CURRENT, this).run(upload);
        uploadsAtReload = frameUploads;
        LOGGER.info("CTM atlas {}: originalFrameTextures={}, retainedFrameTextures={}, streamedSprites={}, originalPixelBytes={}, retainedPixelBytes={}, staticSprites={}, staticBatches={}, peakScratchTextures={}, peakScratchViews={}, frameUploads={}, mipWrites={}, uploadMs={}",
                atlas, originalFrames, retainedFrames, streamedSprites, originalBytes, retainedBytes, staticSprites,
                staticBatches, peakScratchTextures, peakScratchViews, frameUploads, mipWrites,
                String.format(Locale.ROOT, "%.2f", (System.nanoTime() - start) / 1_000_000.0));
    }

    public void recordAnimation(SpriteContents source, int original, int retained) {
        long bytesPerFrame = 0;
        for (int mip = 0; mip < source.byMipLevel.length; mip++) {
            bytesPerFrame += 4L * (source.width() >> mip) * (source.height() >> mip);
        }
        originalFrames += original;
        retainedFrames += retained;
        originalBytes += bytesPerFrame * original;
        retainedBytes += bytesPerFrame * retained;
        if (retained < original) streamedSprites++;
    }

    public void recordStatic(int count, int batchSize, int mipCount) {
        staticSprites = count;
        boolean batched = batchSize > 0 && count > batchSize;
        staticBatches = batched ? Math.ceilDiv(count, batchSize) : (count == 0 ? 0 : 1);
        peakScratchTextures = batched ? batchSize : count;
        peakScratchViews = batched ? batchSize : (long) count * mipCount;
    }

    public void recordFrameUpload(int mipCount) {
        frameUploads++;
        mipWrites += mipCount;
    }

    public void logRetired() {
        if (frameUploads != uploadsAtReload) {
            LOGGER.info("CTM atlas {} retired: totalFrameUploads={}, totalMipWrites={}", atlas, frameUploads, mipWrites);
        }
    }
}
