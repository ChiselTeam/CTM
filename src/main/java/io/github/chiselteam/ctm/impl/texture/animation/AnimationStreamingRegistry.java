package io.github.chiselteam.ctm.impl.texture.animation;

import io.github.chiselteam.ctm.util.AnimationRegistrySnapshot;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.Set;

public final class AnimationStreamingRegistry {
    private static final Set<String> NAMESPACES = new HashSet<>();
    private static final Set<Identifier> SPRITES = new HashSet<>();

    private AnimationStreamingRegistry() {
    }

    public static synchronized void registerNamespace(String namespace) {
        if(namespace == null || namespace.isEmpty() || !Identifier.isValidNamespace(namespace))
            throw new IllegalArgumentException("Invalid sprite namespace: %s".formatted(namespace));

        NAMESPACES.add(namespace);
    }

    public static synchronized void registerSprite(Identifier sprite) {
        if(sprite == null || sprite.getNamespace().isEmpty() || sprite.getPath().isEmpty())
            throw new IllegalArgumentException("Invalid sprite: %s".formatted(sprite));

        SPRITES.add(sprite);
    }

    public static synchronized AnimationRegistrySnapshot snapshot() {
        return new AnimationRegistrySnapshot(NAMESPACES, SPRITES);
    }
}
