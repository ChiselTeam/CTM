package io.github.chiselteam.ctm.client.texture;

import io.github.chiselteam.ctm.util.AnimationStreamingSettings;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class AnimationStreamingConfig {
    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> NAMESPACES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> SPRITES;
    private static final ModConfigSpec.IntValue STATIC_BATCH_SIZE;
    private static final ModConfigSpec.BooleanValue LOG_METRICS;

    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("textureCompat");

        ENABLED = builder
                .comment(
                        "Enable experimental animation frame streaming for eligible atlas sprites.",
                        "Changes take effect on the next full resource reload or client restart."
                )
                .define("streamAnimationFrames", false);

        NAMESPACES = builder
                .comment("Additional sprite namespaces eligible for streaming")
                .defineListAllowEmpty(
                        "streamNamespaces", List.of(), () -> "example_mod",
                        v -> v instanceof String namespace && !namespace.isEmpty() && Identifier.isValidNamespace(namespace)
                );

        SPRITES = builder
                .comment("Additional exact sprite IDs eligible for streaming, such as example_mod:block/clock.")
                .defineListAllowEmpty(
                        "streamSprites", List.of(), () -> "example_mod:block/example",
                        v -> {
                            if (!(v instanceof String id)) return false;
                            int separator = id.indexOf(':');
                            return separator > 0 && separator < id.length() - 1 && Identifier.tryParse(id) != null;
                        }
                );
        STATIC_BATCH_SIZE = builder
                .comment("Maximum static sprite textures staged together. 0 uses the stock atlas upload.")
                .defineInRange("staticAtlasBatchSize", 0, 0, 4096);
        LOG_METRICS = builder
                .comment("Log aggregate texture upload counts and timings on resource reload.")
                .define("logTextureMetrics", false);
        builder.pop();
        SPEC = builder.build();
    }

    private AnimationStreamingConfig() {}

    public static AnimationStreamingSettings readSettings() {
        if (!SPEC.isLoaded()) {
            return new AnimationStreamingSettings(false, Set.of(), Set.of(), 0, false);
        }
        return new AnimationStreamingSettings(ENABLED.get(), Set.copyOf(NAMESPACES.get()),
                SPRITES.get().stream().map(Identifier::parse).collect(Collectors.toUnmodifiableSet()),
                STATIC_BATCH_SIZE.get(), LOG_METRICS.get());
    }
}
