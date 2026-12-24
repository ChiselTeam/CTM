package io.github.chiselteam.ctm.util;

import net.minecraft.resources.Identifier;

import java.util.Set;

public record AnimationStreamingSettings(boolean enabled, Set<String> allowedNamespaces, Set<Identifier> allowedSprites,
                                         int staticAtlasBatchSize, boolean logTextureMetrics) {
}
