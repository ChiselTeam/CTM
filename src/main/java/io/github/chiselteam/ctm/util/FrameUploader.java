package io.github.chiselteam.ctm.util;

@FunctionalInterface
public interface FrameUploader {
    void upload(int sourceFrame, int slot);
}
