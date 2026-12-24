package io.github.chiselteam.ctm.client.texture;

import io.github.chiselteam.ctm.CTM;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;

public final class TextureReloadRegistration {
    private TextureReloadRegistration() {}

    public static void register(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, AnimationStreamingConfig.SPEC);
        bus.addListener(TextureReloadRegistration::registerReloadListener);
    }

    private static void registerReloadListener(AddClientReloadListenersEvent event) {
        event.addListener(
                Identifier.fromNamespaceAndPath(CTM.MOD_ID, "animation_streaming"),
                new AnimationStreamingReloadListener(AnimationStreamingConfig::readSettings)
        );
    }
}
