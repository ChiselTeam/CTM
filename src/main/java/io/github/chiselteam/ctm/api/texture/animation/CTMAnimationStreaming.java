package io.github.chiselteam.ctm.api.texture.animation;

import io.github.chiselteam.ctm.impl.texture.animation.AnimationStreamingRegistry;
import net.minecraft.resources.Identifier;

/**
 * Lets client addons request animation frame streaming for selected sprites.
 * Register during NeoForge client setup to participate in the first resource reload.
 * Later requests take effect on the next full resource reload. The user must enable streaming.
 */
public final class CTMAnimationStreaming {
    private CTMAnimationStreaming() {}

    /**
     * Requests streaming for animated sprites in a given namespace.
     * @param namespace a sprite namespace such as {@code example_mod}
     */
    public static void registerNamespace(String namespace) {
        AnimationStreamingRegistry.registerNamespace(namespace);
    }

    /**
     * Requests streaming for one animated atlas sprite.
     * @param sprite the sprite ID, such as {@code example_mod:block/clock}
     */
    public static void registerSprite(Identifier sprite) {
        AnimationStreamingRegistry.registerSprite(sprite);
    }
}
