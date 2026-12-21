package com.viewrecorder.core;

/**
 * Decides when a frame should be captured so the saved sequence has a stable
 * frame rate even though the render loop runs faster.
 */
public final class CaptureClock {
    private long lastCaptureMillis = Long.MIN_VALUE;

    public void reset() {
        this.lastCaptureMillis = Long.MIN_VALUE;
    }

    /**
     * @return true at most once per {@code 1000 / fps} milliseconds
     */
    public boolean shouldCapture(long nowMillis, int fps) {
        long interval = Math.max(1L, 1000L / Math.max(1, fps));
        if (this.lastCaptureMillis == Long.MIN_VALUE || nowMillis - this.lastCaptureMillis >= interval) {
            this.lastCaptureMillis = nowMillis;
            return true;
        }
        return false;
    }
}
