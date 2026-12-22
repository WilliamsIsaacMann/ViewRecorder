package com.viewrecorder.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** User-tunable recorder settings, stored as {@code config/viewrecorder.json}. */
public final class RecorderSettings {
    public int captureFps = 20;
    public String imageFormat = "jpg";
    public float jpegQuality = 0.9f;
    public String outputDirectory = "recordings";
    public int queueCapacity = 4;
    /** false = world view without HUD; true = the whole screen including HUD. */
    public boolean captureHud = false;
    /** Stop automatically when the scene returns to its first frame. */
    public boolean loopAutoStop = true;
    /** Seconds recorded before loop matching starts. */
    public int loopWarmupSeconds = 5;
    /** Percentage of thumbnail cells that must match the first frame. */
    public double loopMatchPercent = 99.0;
    /** Brightness tolerance for a thumbnail cell to count as matching. */
    public int loopCellTolerance = 8;
    /** Allowed difference from the anchor as a multiple of one ordinary frame step. */
    public double loopMatchRatio = 1.5;

    /** Clamps hostile or hand-edited values into something the recorder supports. */
    public RecorderSettings sanitized() {
        RecorderSettings result = new RecorderSettings();
        result.captureFps = Math.max(1, Math.min(120, this.captureFps));
        result.imageFormat = "png".equalsIgnoreCase(this.imageFormat) ? "png" : "jpg";
        result.jpegQuality = Math.max(0.1f, Math.min(1.0f, this.jpegQuality));
        result.outputDirectory = (this.outputDirectory == null
                || this.outputDirectory.trim().isEmpty()) ? "recordings" : this.outputDirectory;
        result.queueCapacity = Math.max(1, Math.min(16, this.queueCapacity));
        result.captureHud = this.captureHud;
        result.loopAutoStop = this.loopAutoStop;
        result.loopWarmupSeconds = Math.max(0, Math.min(120, this.loopWarmupSeconds));
        result.loopMatchPercent = Math.max(50.0, Math.min(100.0, this.loopMatchPercent));
        result.loopCellTolerance = Math.max(1, Math.min(64, this.loopCellTolerance));
        result.loopMatchRatio = Math.max(1.0, Math.min(10.0, this.loopMatchRatio));
        return result;
    }

    public static RecorderSettings load(Path configDirectory) {
        Path file = configDirectory.resolve("viewrecorder.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                RecorderSettings loaded = gson.fromJson(reader, RecorderSettings.class);
                if (loaded != null) {
                    return loaded.sanitized();
                }
            } catch (IOException | RuntimeException ignored) {
                // Fall back to defaults; a broken config must not break recording.
            }
        }
        RecorderSettings defaults = new RecorderSettings();
        try {
            Files.createDirectories(configDirectory);
            Files.write(file, gson.toJson(defaults).getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // Read-only config directory: defaults still work for this session.
        }
        return defaults;
    }
}
