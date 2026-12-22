package com.viewrecorder.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecorderSettingsTest {
    @Test
    void defaultsAreSane() {
        RecorderSettings settings = new RecorderSettings().sanitized();
        assertEquals(20, settings.captureFps);
        assertEquals("jpg", settings.imageFormat);
        assertEquals(0.9f, settings.jpegQuality, 1.0e-4f);
        assertEquals("recordings", settings.outputDirectory);
        assertEquals(4, settings.queueCapacity);
        assertFalse(settings.captureHud);
        assertTrue(settings.loopAutoStop);
        assertEquals(5, settings.loopWarmupSeconds);
        assertEquals(99.0, settings.loopMatchPercent, 1.0e-6);
        assertEquals(8, settings.loopCellTolerance);
        assertEquals(1.5, settings.loopMatchRatio, 1.0e-6);
    }

    @Test
    void clampsHostileValues() {
        RecorderSettings settings = new RecorderSettings();
        settings.captureFps = 1000;
        settings.imageFormat = "bmp";
        settings.jpegQuality = 5.0f;
        settings.outputDirectory = "  ";
        settings.queueCapacity = 0;
        settings.loopWarmupSeconds = -3;
        settings.loopMatchPercent = 150.0;
        settings.loopCellTolerance = 0;
        settings.loopMatchRatio = 0.1;
        RecorderSettings sane = settings.sanitized();
        assertEquals(120, sane.captureFps);
        assertEquals("jpg", sane.imageFormat);
        assertEquals(1.0f, sane.jpegQuality, 1.0e-4f);
        assertEquals("recordings", sane.outputDirectory);
        assertEquals(1, sane.queueCapacity);
        assertEquals(0, sane.loopWarmupSeconds);
        assertEquals(100.0, sane.loopMatchPercent, 1.0e-6);
        assertEquals(1, sane.loopCellTolerance);
        assertEquals(1.0, sane.loopMatchRatio, 1.0e-6);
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
