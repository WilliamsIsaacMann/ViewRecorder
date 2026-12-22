package com.viewrecorder.core;

/**
 * Compares frames against the first frame of a recording to find the moment
 * the scene has returned to where it started.
 *
 * <p>Similarity alone is not enough: a slowly drifting scene can look 94%
 * like its start at almost any moment, so a plain "percent within tolerance"
 * rule fires far too early. The matcher therefore also learns the typical
 * frame-to-frame motion of the current recording and only accepts a frame
 * whose difference from the anchor is comparable to one ordinary frame step
 * (configurable ratio). Frames are reduced to a grayscale thumbnail first.</p>
 */
public final class LoopMatcher {
    public static final int COLUMNS = 96;
    public static final int ROWS = 54;

    /** Result of comparing one frame against the anchor. */
    public static final class Match {
        private final boolean matched;
        private final double percent;
        private final double meanDiff;
        private final double baseline;

        Match(boolean matched, double percent, double meanDiff, double baseline) {
            this.matched = matched;
            this.percent = percent;
            this.meanDiff = meanDiff;
            this.baseline = baseline;
        }

        public boolean matched() {
            return this.matched;
        }

        public double percent() {
            return this.percent;
        }

        public double meanDiff() {
            return this.meanDiff;
        }

        public double baseline() {
            return this.baseline;
        }
    }

    private final int[] anchor = new int[COLUMNS * ROWS];
    private boolean anchorSet;
    private int[] previous;
    private double motionBaseline;
    private boolean baselineSet;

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

    /** Feeds every captured frame; learns the typical frame-to-frame motion. */
    public void observeMotion(int[] thumbnail) {
        if (this.previous != null) {
            double difference = meanDiff(this.previous, thumbnail);
            this.motionBaseline = this.baselineSet
                    ? this.motionBaseline * 0.9 + difference * 0.1
                    : difference;
            this.baselineSet = true;
        }
        this.previous = thumbnail;
    }

    public boolean hasBaseline() {
        return this.baselineSet;
    }

    public double motionBaseline() {
        return this.motionBaseline;
    }

    /**
     * @param requiredPercent minimum percentage of thumbnail cells within tolerance
     * @param cellTolerance   per-cell brightness difference treated as equal
     * @param maxRatio        maximum allowed anchor difference as a multiple of
     *                        one ordinary frame step
     */
    public Match evaluate(int[] thumbnail, double requiredPercent, int cellTolerance,
                          double maxRatio) {
        double difference = this.anchorSet ? meanDiff(this.anchor, thumbnail) : Double.MAX_VALUE;
        double percent = this.anchorSet ? percentWithin(this.anchor, thumbnail, cellTolerance) : 0.0;
        boolean matched = this.anchorSet && this.baselineSet
                && this.motionBaseline > 0.02
                && difference <= maxRatio * this.motionBaseline
                && percent >= requiredPercent;
        return new Match(matched, percent, difference, this.motionBaseline);
    }

    public static double meanDiff(int[] a, int[] b) {
        long total = 0;
        for (int i = 0; i < a.length; i++) {
            total += Math.abs(a[i] - b[i]);
        }
        return total / (double) a.length;
    }

    public static double percentWithin(int[] a, int[] b, int tolerance) {
        int matching = 0;
        for (int i = 0; i < a.length; i++) {
            if (Math.abs(a[i] - b[i]) <= tolerance) {
                matching++;
            }
        }
        return matching * 100.0 / a.length;
    }
}
