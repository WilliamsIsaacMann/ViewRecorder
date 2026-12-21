package com.viewrecorder.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * One F9-to-F9 recording: its directory layout, the frame writer and the
 * metadata written when it ends.
 */
public final class RecordingSession {
    private static final DateTimeFormatter DIRECTORY_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);

    private final Path directory;
    private final FrameWriter writer;
    private final int width;
    private final int height;
    private final int captureFps;
    private final String format;
    private final long startedAtMillis;

    private RecordingSession(Path directory, FrameWriter writer, int width, int height,
                             int captureFps, String format, long startedAtMillis) {
        this.directory = directory;
        this.writer = writer;
        this.width = width;
        this.height = height;
        this.captureFps = captureFps;
        this.format = format;
        this.startedAtMillis = startedAtMillis;
    }

    public static RecordingSession open(RecorderSettings settings, Path gameDirectory,
                                        int width, int height, long nowMillis) throws IOException {
        Path directory = gameDirectory.resolve(settings.outputDirectory)
                .resolve("recording-" + DIRECTORY_STAMP.format(LocalDateTime.now()));
        Path frames = directory.resolve("frames");
        Files.createDirectories(frames);
        FrameWriter writer = new FrameWriter(frames, directory.resolve("frames.csv"),
                settings.queueCapacity, settings.imageFormat, settings.jpegQuality, nowMillis);
        return new RecordingSession(directory, writer, width, height,
                settings.captureFps, settings.imageFormat, nowMillis);
    }

    public boolean submit(CapturedFrame frame) {
        return this.writer.submit(frame);
    }

    public Path directory() {
        return this.directory;
    }

    /** Drains the queue, writes metadata and returns the writer's honest counters. */
    public FrameWriter.Summary finish(long timeoutMillis, long nowMillis) {
        FrameWriter.Summary summary = this.writer.finish(timeoutMillis);
        RecordingMetadata metadata = new RecordingMetadata();
        metadata.format = this.format;
        metadata.width = this.width;
        metadata.height = this.height;
        metadata.captureFps = this.captureFps;
        metadata.framesWritten = summary.written();
        metadata.framesDropped = summary.dropped();
        metadata.framesFailed = summary.failed();
        metadata.complete = summary.complete();
        metadata.startedAtMillis = this.startedAtMillis;
        metadata.stoppedAtMillis = nowMillis;
        try {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            Files.write(this.directory.resolve("metadata.json"),
                    gson.toJson(metadata).getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // The frames themselves are already on disk; metadata is best effort.
        }
        return summary;
    }

    /** Serializable description of a finished recording. */
    public static final class RecordingMetadata {
        public String format;
        public int width;
        public int height;
        public int captureFps;
        public int framesWritten;
        public int framesDropped;
        public int framesFailed;
        public boolean complete;
        public long startedAtMillis;
        public long stoppedAtMillis;
    }
}
