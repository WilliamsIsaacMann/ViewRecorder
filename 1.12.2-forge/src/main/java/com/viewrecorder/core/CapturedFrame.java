package com.viewrecorder.core;

/** Immutable frame captured from the game view, owned by whatever takes it. */
public final class CapturedFrame {
    private final int width;
    private final int height;
    private final int[] pixels;
    private final long timestampMillis;

    public CapturedFrame(int width, int height, int[] pixels, long timestampMillis) {
        this.width = width;
        this.height = height;
        this.pixels = pixels;
        this.timestampMillis = timestampMillis;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    /** Pixels in ARGB order, row-major, top-down. */
    public int[] pixels() {
        return this.pixels;
    }

    public long timestampMillis() {
        return this.timestampMillis;
    }
}
