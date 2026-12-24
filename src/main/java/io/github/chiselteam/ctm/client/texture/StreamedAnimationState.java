package io.github.chiselteam.ctm.client.texture;

import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.chiselteam.ctm.impl.texture.animation.AnimationFrameSlots;
import net.minecraft.client.renderer.texture.SpriteContents;

public interface StreamedAnimationState {
    void ctm$attachStreaming(AnimationFrameSlots slots, SpriteContents source, int frameRowSize, GpuTextureView[] slotViews);
    void ctm$prepareStreaming();
    boolean ctm$hasStreaming();
}
