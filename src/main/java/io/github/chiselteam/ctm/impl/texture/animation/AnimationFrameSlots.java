package io.github.chiselteam.ctm.impl.texture.animation;

import io.github.chiselteam.ctm.util.FrameUploader;

import java.util.HashSet;

public final class AnimationFrameSlots {
    private final int[] sequence;
    private final boolean interpolated;
    private final int[] slotFrames;

    private static final int EMPTY_SLOT = -1;

    public AnimationFrameSlots(int[] sequence, boolean interpolated, int[] initialSlotFrames) {
        this.sequence = sequence.clone();
        this.interpolated = interpolated;
        this.slotFrames = initialSlotFrames.clone();

        if(this.sequence.length == 0) throw new IllegalArgumentException("Playback sequence must contain at least one frame");

        var expectedSlots = interpolated ? 2 : 1;
        if(slotFrames.length != expectedSlots) throw new IllegalArgumentException("Expected %d resident frame slots".formatted(expectedSlots));

        var playbackFrames = new HashSet<Integer>();
        var residentFrames = new HashSet<Integer>();

        for(var frame : this.sequence) {
            if(frame < 0) throw new IllegalArgumentException("Negative source frame index: %d".formatted(frame));
            playbackFrames.add(frame);
        }

        for(var frame : this.slotFrames) {
            if(!playbackFrames.contains(frame)) throw new IllegalArgumentException("Resident frame is absent from playback: %d".formatted(frame));
            if(!residentFrames.add(frame)) throw new IllegalArgumentException("Duplicate resident frame: %d".formatted(frame));
        }
    }

    public int slotFor(int sourceFrame) {
        if(sourceFrame < 0) throw new IllegalArgumentException("Negative source frame index: %d".formatted(sourceFrame));

        for(var slot = 0; slot < slotFrames.length; slot++) {
            if(slotFrames[slot] == sourceFrame) return slot;
        }

        throw new IllegalStateException("Source frame is not resident: %d".formatted(sourceFrame));
    }

    public void prepare(int playbackPosition, FrameUploader uploader) {
        var currentFrame = sequence[playbackPosition];
        var nextFrame = interpolated ? sequence[(playbackPosition + 1) % sequence.length] : currentFrame;
        var currentSlot = -1;
        var nextSlot = -1;

        for(var slot = 0; slot < slotFrames.length; slot++) {
            if(slotFrames[slot] == currentFrame) currentSlot = slot;
            if(slotFrames[slot] == nextFrame) nextSlot = slot;
        }

        if(currentSlot == -1) {
            currentSlot = nextSlot == 0 ? 1 : 0;
            slotFrames[currentSlot] = EMPTY_SLOT;
            uploader.upload(currentFrame, currentSlot);
            slotFrames[currentSlot] = currentFrame;
        }

        if(nextFrame != currentFrame && nextSlot == -1) {
            nextSlot = 1 - currentSlot;
            slotFrames[nextSlot] = EMPTY_SLOT;
            uploader.upload(nextFrame, nextSlot);
            slotFrames[nextSlot] = nextFrame;
        }
    }
}
