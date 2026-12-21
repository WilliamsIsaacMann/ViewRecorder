package com.viewrecorder.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoopMatcherTest {
    private static int[] solid(int width, int height, int argb) {
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = argb;
        }
        return pixels;
    }

    @Test
    void thumbnailOfARedFrameIsRedLumaEverywhere() {
        int[] thumb = LoopMatcher.thumbnail(solid(100, 60, 0xFFFF0000), 100, 60);
        assertEquals(LoopMatcher.COLUMNS * LoopMatcher.ROWS, thumb.length);
        for (int value : thumb) {
            assertEquals(76, value);
        }
    }

    @Test
    void thumbnailOfHalfBlackHalfWhiteSplitsColumns() {
        int width = 64;
        int height = 36;
        int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = x < width / 2 ? 0xFF000000 : 0xFFFFFFFF;
            }
        }
        int[] thumb = LoopMatcher.thumbnail(pixels, width, height);
        assertEquals(0, thumb[0]);
        assertEquals(255, thumb[LoopMatcher.COLUMNS - 1]);
    }

    @Test
    void identicalFramesMatchAtOneHundredPercent() {
        LoopMatcher matcher = new LoopMatcher();
        int[] thumb = LoopMatcher.thumbnail(solid(80, 45, 0xFF336699), 80, 45);
        assertFalse(matcher.hasAnchor());
        assertFalse(matcher.matches(thumb, 97.0));
        matcher.setAnchor(thumb);
        assertTrue(matcher.hasAnchor());
        assertEquals(100.0, matcher.matchPercent(thumb), 1.0e-6);
        assertTrue(matcher.matches(thumb, 97.0));
    }

    @Test
    void partiallyChangedFrameScoresProportionally() {
        LoopMatcher matcher = new LoopMatcher();
        int[] anchor = new int[LoopMatcher.COLUMNS * LoopMatcher.ROWS];
        matcher.setAnchor(anchor);
        int[] candidate = new int[anchor.length];
        int changedCells = anchor.length / 2;
        for (int i = 0; i < changedCells; i++) {
            candidate[i] = 255;
        }
        double percent = matcher.matchPercent(candidate);
        assertEquals(50.0, percent, 1.0);
        assertFalse(matcher.matches(candidate, 97.0));
    }

    @Test
    void smallBrightnessNoiseStillMatches() {
        LoopMatcher matcher = new LoopMatcher();
        int[] anchor = new int[LoopMatcher.COLUMNS * LoopMatcher.ROWS];
        for (int i = 0; i < anchor.length; i++) {
            anchor[i] = 100;
        }
        matcher.setAnchor(anchor);
        int[] candidate = new int[anchor.length];
        for (int i = 0; i < candidate.length; i++) {
            candidate[i] = 100 + (i % 5 == 0 ? LoopMatcher.CELL_TOLERANCE : -LoopMatcher.CELL_TOLERANCE);
        }
        assertEquals(100.0, matcher.matchPercent(candidate), 1.0e-6);
        assertTrue(matcher.matches(candidate, 97.0));
    }
}
