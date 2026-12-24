package io.github.chiselteam.ctm.client.texture;

import com.mojang.logging.LogUtils;
import io.github.chiselteam.ctm.impl.texture.animation.AnimationStreamingPolicy;
import io.github.chiselteam.ctm.impl.texture.animation.AnimationStreamingRegistry;
import io.github.chiselteam.ctm.util.AnimationStreamingSettings;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener.SharedState;
import net.minecraft.server.packs.resources.PreparableReloadListener.StateKey;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class AnimationStreamingReloadState {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final StateKey<UploadPolicy> POLICY = new StateKey<>();
    private static final ScopedValue<UploadPolicy> UPLOAD_POLICY = ScopedValue.newInstance();

    private AnimationStreamingReloadState() {}

    public static void capture(SharedState reload, AnimationStreamingSettings settings) {
        var registrations = AnimationStreamingRegistry.snapshot();
        var streaming = new AnimationStreamingPolicy(settings.enabled(), registrations,
                settings.allowedNamespaces(), settings.allowedSprites());
        reload.set(POLICY, new UploadPolicy(streaming, settings.staticAtlasBatchSize(), settings.logTextureMetrics()));
        if (settings.enabled() || settings.staticAtlasBatchSize() > 0 || settings.logTextureMetrics()) {
            LOGGER.info("CTM texture compatibility: streaming={}, namespaces={}, sprites={}, addon namespaces={}, addon sprites={}, static batch size={}, metrics={}",
                    settings.enabled(), settings.allowedNamespaces(), settings.allowedSprites(), registrations.namespaces(),
                    registrations.sprites(), settings.staticAtlasBatchSize(), settings.logTextureMetrics());
        }
    }

    public static UploadPolicy get(SharedState reload) {
        return reload.get(POLICY);
    }

    public static void runWithUploadPolicy(UploadPolicy policy, Runnable upload) {
        ScopedValue.where(UPLOAD_POLICY, policy).run(upload);
    }

    public static boolean shouldStreamDuringUpload(Identifier sprite) {
        return UPLOAD_POLICY.isBound() && UPLOAD_POLICY.get().streaming().shouldStream(sprite);
    }

    public static @Nullable UploadPolicy currentUploadPolicy() {
        return UPLOAD_POLICY.isBound() ? UPLOAD_POLICY.get() : null;
    }

    public record UploadPolicy(AnimationStreamingPolicy streaming, int staticAtlasBatchSize, boolean logTextureMetrics) {
        public boolean isActive() {
            return streaming.enabled() || staticAtlasBatchSize > 0 || logTextureMetrics;
        }
    }
}
