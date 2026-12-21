package com.viewrecorder.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptureClockTest {
    @Test
    void firstFrameIsAlwaysCaptured() {
        assertTrue(new CaptureClock().shouldCapture(123_456L, 20));
    }

    @Test
    void respectsTheFrameInterval() {
        CaptureClock clock = new CaptureClock();
        assertTrue(clock.shouldCapture(1000L, 20));   // 50 ms interval
        assertFalse(clock.shouldCapture(1010L, 20));
        assertFalse(clock.shouldCapture(1049L, 20));
        assertTrue(clock.shouldCapture(1050L, 20));
        assertFalse(clock.shouldCapture(1060L, 20));
        assertTrue(clock.shouldCapture(1100L, 20));
    }

    @Test
    void higherFpsCapturesMoreOften() {
        CaptureClock slow = new CaptureClock();
        CaptureClock fast = new CaptureClock();
        int slowCaptures = 0;
        int fastCaptures = 0;
        for (long t = 0; t < 1000; t += 10) {
            if (slow.shouldCapture(t, 5)) {
                slowCaptures++;
            }
            if (fast.shouldCapture(t, 50)) {
                fastCaptures++;
            }
        }
        assertTrue(fastCaptures > slowCaptures);
    }

    @Test
    void resetAllowsImmediateCapture() {
        CaptureClock clock = new CaptureClock();
        assertTrue(clock.shouldCapture(0L, 1));
        assertFalse(clock.shouldCapture(10L, 1));
        clock.reset();
        assertTrue(clock.shouldCapture(10L, 1));
    }
}
