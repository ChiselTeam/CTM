package io.github.chiselteam.ctm.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$FrameInfo")
public interface FrameInfoAccessor {

    @Accessor("index")
    int ctm$getIndex();
}
