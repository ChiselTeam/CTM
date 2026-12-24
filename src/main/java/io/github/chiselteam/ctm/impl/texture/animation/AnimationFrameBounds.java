package io.github.chiselteam.ctm.impl.texture.animation;

public final class AnimationFrameBounds {
    private AnimationFrameBounds() {}

    public static boolean fits(int frame, int framesPerRow, int width, int height,
                               int mip, int sheetWidth, int sheetHeight) {
        if (frame < 0 || framesPerRow <= 0 || width <= 0 || height <= 0 || mip < 0 || mip >= Integer.SIZE) {
            return false;
        }
        int mipWidth = width >> mip;
        int mipHeight = height >> mip;
        long sourceX = ((long) (frame % framesPerRow) * width) >> mip;
        long sourceY = ((long) (frame / framesPerRow) * height) >> mip;
        return mipWidth > 0 && mipHeight > 0 && sourceX + mipWidth <= sheetWidth && sourceY + mipHeight <= sheetHeight;
    }
}
