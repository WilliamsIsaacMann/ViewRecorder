package com.viewrecorder.core;

/**
 * Compares frames against the first frame of a recording to find the moment
 * the scene has returned to where it started, so the clip can loop.
 *
 * <p>Frames are reduced to a small grayscale thumbnail (box-averaged), and a
 * candidate matches when almost every cell is within {@link #CELL_TOLERANCE}
 * brightness levels of the anchor. Pure Java so the matching logic is unit
 * tested without launching the game.</p>
 */
public final class LoopMatcher {
    public static final int COLUMNS = 64;
    public static final int ROWS = 36;
    public static final int CELL_TOLERANCE = 12;

    private final int[] anchor = new int[COLUMNS * ROWS];
    private boolean anchorSet;

    /** Box-averaged grayscale thumbnail (0..255) of an ARGB frame. */
    public static int[] thumbnail(int[] argb, int width, int height) {
        long[] sums = new long[COLUMNS * ROWS];
        int[] counts = new int[COLUMNS * ROWS];
        int xStride = Math.max(1, width / (COLUMNS * 4));
        int yStride = Math.max(1, height / (ROWS * 4));
        for (int y = 0; y < height; y += yStride) {
            int cellRow = (y * ROWS / height) * COLUMNS;
            int lineOffset = y * width;
            for (int x = 0; x < width; x += xStride) {
                int pixel = argb[lineOffset + x];
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8) & 0xFF;
                int b = pixel & 0xFF;
                int luma = (r * 299 + g * 587 + b * 114) / 1000;
                int cell = cellRow + (x * COLUMNS / width);
                sums[cell] += luma;
                counts[cell]++;
            }
        }
        int[] thumbnail = new int[COLUMNS * ROWS];
        for (int i = 0; i < thumbnail.length; i++) {
            thumbnail[i] = counts[i] == 0 ? 0 : (int) (sums[i] / counts[i]);
        }
        return thumbnail;
    }

    public void setAnchor(int[] thumbnail) {
        System.arraycopy(thumbnail, 0, this.anchor, 0, this.anchor.length);
        this.anchorSet = true;
    }

    public boolean hasAnchor() {
        return this.anchorSet;
    }

    /** Percentage of cells whose brightness is within tolerance of the anchor. */
    public double matchPercent(int[] thumbnail) {
        if (!this.anchorSet) {
            return 0.0;
        }
        int matching = 0;
        for (int i = 0; i < this.anchor.length; i++) {
            if (Math.abs(this.anchor[i] - thumbnail[i]) <= CELL_TOLERANCE) {
                matching++;
            }
        }
        return matching * 100.0 / this.anchor.length;
    }

    public boolean matches(int[] thumbnail, double requiredPercent) {
        return this.anchorSet && matchPercent(thumbnail) >= requiredPercent;
    }
}
