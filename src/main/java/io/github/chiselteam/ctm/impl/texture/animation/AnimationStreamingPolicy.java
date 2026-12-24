package io.github.chiselteam.ctm.impl.texture.animation;

import io.github.chiselteam.ctm.util.AnimationRegistrySnapshot;
import net.minecraft.resources.Identifier;

import java.util.Objects;
import java.util.Set;

public record AnimationStreamingPolicy(boolean enabled, AnimationRegistrySnapshot registration, Set<String> allowedNamespaces, Set<Identifier> allowedSprites) {
    public AnimationStreamingPolicy {
        Objects.requireNonNull(registration, "Registrations cannot be null");
        allowedNamespaces = Set.copyOf(allowedNamespaces);
        allowedSprites = Set.copyOf(allowedSprites);
    }

    public boolean shouldStream(Identifier sprite) {
        if(!enabled) return false;
        return allowedSprites.contains(sprite)
                || allowedNamespaces.contains(sprite.getNamespace())
                || registration.matches(sprite);
    }
}
