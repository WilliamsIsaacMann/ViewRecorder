package com.viewrecorder.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoopMatcherTest {
    private static final int CELLS = LoopMatcher.COLUMNS * LoopMatcher.ROWS;

    private static int[] solid(int width, int height, int argb) {
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = argb;
        }
        return pixels;
    }

    private static int[] filled(int value) {
        int[] cells = new int[CELLS];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = value;
        }
        return cells;
    }

    @Test
    void thumbnailOfARedFrameIsRedLumaEverywhere() {
        int[] thumb = LoopMatcher.thumbnail(solid(100, 60, 0xFFFF0000), 100, 60);
        assertEquals(CELLS, thumb.length);
        for (int value : thumb) {
            assertEquals(76, value);
        }
    }

    @Test
    void thumbnailOfHalfBlackHalfWhiteSplitsColumns() {
        int width = 96;
        int height = 54;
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
    void meanAndPercentAreExactOnIdenticalCells() {
        int[] a = filled(100);
        int[] b = filled(100);
        assertEquals(0.0, LoopMatcher.meanDiff(a, b), 1.0e-9);
        assertEquals(100.0, LoopMatcher.percentWithin(a, b, 8), 1.0e-9);
    }

    @Test
    void learnsTheFrameToFrameMotion() {
        LoopMatcher matcher = new LoopMatcher();
        assertFalse(matcher.hasBaseline());
        matcher.observeMotion(filled(100));
        assertFalse(matcher.hasBaseline());
        matcher.observeMotion(filled(105));
        assertTrue(matcher.hasBaseline());
        assertEquals(5.0, matcher.motionBaseline(), 1.0e-6);
    }

    @Test
    void matchesOnlyWhenCloseToTheAnchorAndToOneFrameStep() {
        LoopMatcher matcher = new LoopMatcher();
        matcher.setAnchor(filled(100));
        matcher.observeMotion(filled(100));
        matcher.observeMotion(filled(105)); // one ordinary step = 5

        LoopMatcher.Match near = matcher.evaluate(filled(103), 99.0, 8, 1.5);
        assertTrue(near.matched());
        assertEquals(100.0, near.percent(), 1.0e-9);

        LoopMatcher.Match far = matcher.evaluate(filled(140), 99.0, 8, 1.5);
        assertFalse(far.matched());
        assertEquals(0.0, far.percent(), 1.0e-9);
    }

    @Test
    void rejectsWhenPercentIsHighButDifferenceExceedsTheRatio() {
        LoopMatcher matcher = new LoopMatcher();
        matcher.setAnchor(filled(100));
        matcher.observeMotion(filled(100));
        matcher.observeMotion(filled(101)); // one step = 1

        int[] candidate = filled(107); // 7 > 1.5 * 1, but within 8 tolerance
        LoopMatcher.Match match = matcher.evaluate(candidate, 99.0, 8, 1.5);
        assertEquals(100.0, match.percent(), 1.0e-9);
        assertFalse(match.matched());
    }

    @Test
    void noMatchWithoutAnchorOrBaseline() {
        LoopMatcher matcher = new LoopMatcher();
        assertFalse(matcher.evaluate(filled(100), 99.0, 8, 1.5).matched());
        matcher.setAnchor(filled(100));
        assertFalse(matcher.evaluate(filled(100), 99.0, 8, 1.5).matched());
    }
}
