package io.github.chiselteam.ctm.util;

import net.minecraft.resources.Identifier;

import java.util.Set;

public record AnimationRegistrySnapshot(Set<String> namespaces, Set<Identifier> sprites) {
    public AnimationRegistrySnapshot {
        namespaces = Set.copyOf(namespaces);
        sprites = Set.copyOf(sprites);
    }

    public boolean matches(Identifier sprite) {
        return sprites.contains(sprite) || namespaces.contains(sprite.getNamespace());
    }
}
