package com.viewrecorder.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecorderSettingsTest {
    @Test
    void defaultsAreSane() {
        RecorderSettings settings = new RecorderSettings().sanitized();
        assertEquals(20, settings.captureFps);
        assertEquals("jpg", settings.imageFormat);
        assertEquals(0.9f, settings.jpegQuality, 1.0e-4f);
        assertEquals("recordings", settings.outputDirectory);
        assertEquals(4, settings.queueCapacity);
    }

    @Test
    void clampsHostileValues() {
        RecorderSettings settings = new RecorderSettings();
        settings.captureFps = 1000;
        settings.imageFormat = "bmp";
        settings.jpegQuality = 5.0f;
        settings.outputDirectory = "  ";
        settings.queueCapacity = 0;
        RecorderSettings sane = settings.sanitized();
        assertEquals(120, sane.captureFps);
        assertEquals("jpg", sane.imageFormat);
        assertEquals(1.0f, sane.jpegQuality, 1.0e-4f);
        assertEquals("recordings", sane.outputDirectory);
        assertEquals(1, sane.queueCapacity);
    }

    @Test
    void keepsPngAndLowFps() {
        RecorderSettings settings = new RecorderSettings();
        settings.captureFps = -5;
        settings.imageFormat = "PNG";
        RecorderSettings sane = settings.sanitized();
        assertEquals(1, sane.captureFps);
        assertEquals("png", sane.imageFormat);
    }
}
