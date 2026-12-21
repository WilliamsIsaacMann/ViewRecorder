package com.viewrecorder.core;

/** Immutable frame captured from the game view, owned by whatever takes it. */
public record CapturedFrame(int width, int height, int[] pixels, long timestampMillis) {
}
