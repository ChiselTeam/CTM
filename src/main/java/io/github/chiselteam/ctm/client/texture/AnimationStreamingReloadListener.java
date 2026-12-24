package io.github.chiselteam.ctm.client.texture;

import io.github.chiselteam.ctm.util.AnimationStreamingSettings;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.util.Unit;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

public class AnimationStreamingReloadListener implements PreparableReloadListener {
    private final Supplier<AnimationStreamingSettings> readSettings;

    public AnimationStreamingReloadListener(Supplier<AnimationStreamingSettings> readSettings) {
        this.readSettings = readSettings;
    }

    @Override
    public @NonNull CompletableFuture<Void> reload(@NonNull SharedState reload, @NonNull Executor taskExecutor, @NonNull PreparationBarrier preparationBarrier, @NonNull Executor reloadExecutor) {
        return preparationBarrier.wait(Unit.INSTANCE).thenApply(_ -> null);
    }

    @Override
    public void prepareSharedState(@NonNull SharedState reload) {
        var settings = readSettings.get();
        AnimationStreamingReloadState.capture(reload, settings);
    }
}
