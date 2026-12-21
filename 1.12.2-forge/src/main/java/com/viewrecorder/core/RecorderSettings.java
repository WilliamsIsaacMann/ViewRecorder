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

    /** Clamps hostile or hand-edited values into something the recorder supports. */
    public RecorderSettings sanitized() {
        RecorderSettings result = new RecorderSettings();
        result.captureFps = Math.max(1, Math.min(120, this.captureFps));
        result.imageFormat = "png".equalsIgnoreCase(this.imageFormat) ? "png" : "jpg";
        result.jpegQuality = Math.max(0.1f, Math.min(1.0f, this.jpegQuality));
        result.outputDirectory = (this.outputDirectory == null
                || this.outputDirectory.trim().isEmpty()) ? "recordings" : this.outputDirectory;
        result.queueCapacity = Math.max(1, Math.min(16, this.queueCapacity));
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
