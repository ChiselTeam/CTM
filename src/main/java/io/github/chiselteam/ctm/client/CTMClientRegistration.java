package io.github.chiselteam.ctm.client;

import io.github.chiselteam.ctm.CTM;
import io.github.chiselteam.ctm.api.datagen.CTMBlockModelDefinition;
import io.github.chiselteam.ctm.api.datagen.LayeredCTMBlockModelDefinition;
import io.github.chiselteam.ctm.client.unbaked.UnbakedConnectedTextureBlockStateModel;
import io.github.chiselteam.ctm.client.unbaked.UnbakedEldritchBlockStateModel;
import io.github.chiselteam.ctm.client.unbaked.UnbakedLayeredCTMBlockStateModel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = CTM.MOD_ID, value = Dist.CLIENT)
public final class CTMClientRegistration {
    private CTMClientRegistration() {}

    @SubscribeEvent
    public static void registerModelCodecs(RegisterEvent event) {
        event.register(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE, helper -> {
            helper.register(CTM.CTM_MODEL_ID, UnbakedConnectedTextureBlockStateModel.CODEC);
            helper.register(CTM.LAYERED_CTM_MODEL_ID, UnbakedLayeredCTMBlockStateModel.CODEC);
            helper.register(CTM.ELDRITCH_MODEL_ID, UnbakedEldritchBlockStateModel.CODEC);
        });
        event.register(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_DISPATCHER_TYPE, helper -> {
            helper.register(CTM.CTM_DEFINITION_ID, CTMBlockModelDefinition.CODEC);
            helper.register(CTM.LAYERED_CTM_MODEL_ID, LayeredCTMBlockModelDefinition.CODEC);
        });
    }
}
