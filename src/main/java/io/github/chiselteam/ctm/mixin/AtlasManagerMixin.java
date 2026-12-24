package io.github.chiselteam.ctm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.chiselteam.ctm.client.texture.AnimationStreamingReloadState;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

@Mixin(AtlasManager.class)
abstract class AtlasManagerMixin {

    @WrapOperation(
            method = "reload",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/concurrent/CompletableFuture;thenAcceptAsync("
                            + "Ljava/util/function/Consumer;Ljava/util/concurrent/Executor;)"
                            + "Ljava/util/concurrent/CompletableFuture;",
                    remap = false
            ),
            require = 1,
            allow = 1
    )
    private CompletableFuture<Void> ctm$wrapAtlasUpload(CompletableFuture<?> ready, Consumer<Object> upload, Executor executor, Operation<CompletableFuture<Void>> original, @Local(argsOnly = true)PreparableReloadListener.SharedState reload) {
        var policy = AnimationStreamingReloadState.get(reload);
        if (!policy.isActive()) return original.call(ready, upload, executor);

        Consumer<Object> uploadWithPolicy = result -> AnimationStreamingReloadState.runWithUploadPolicy(policy, () -> upload.accept(result));
        return original.call(ready, uploadWithPolicy, executor);
    }
}
