package com.viewrecorder.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrameWriterTest {

    private static CapturedFrame frame(long timestamp) {
        int[] pixels = new int[16];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = 0xFF336699;
        }
        return new CapturedFrame(4, 4, pixels, timestamp);
    }

    @Test
    void writesEveryAcceptedFrameInOrder(@TempDir Path directory) throws IOException {
        Path frames = Files.createDirectories(directory.resolve("frames"));
        FrameWriter writer = new FrameWriter(frames, directory.resolve("frames.csv"),
                8, "png", 1.0f, 1000L);
        for (int i = 0; i < 5; i++) {
            assertTrue(writer.submit(frame(1000L + i * 50L)));
        }
        FrameWriter.Summary summary = writer.finish(5000L);
        assertTrue(summary.complete());
        assertEquals(5, summary.written());
        assertEquals(0, summary.failed());
        try (Stream<Path> files = Files.list(frames)) {
            List<Path> written = files.sorted().collect(Collectors.toList());
            assertEquals(5, written.size());
            assertEquals("000001.png", written.get(0).getFileName().toString());
            assertEquals("000005.png", written.get(4).getFileName().toString());
        }
        List<String> csv = Files.readAllLines(directory.resolve("frames.csv"));
        assertEquals(6, csv.size());
        assertEquals("frame,timestampMs", csv.get(0));
    }

    @Test
    void neverLosesOrDuplicatesAFrame(@TempDir Path directory) throws IOException {
        Path frames = Files.createDirectories(directory.resolve("frames"));
        FrameWriter writer = new FrameWriter(frames, directory.resolve("frames.csv"),
                1, "png", 1.0f, 0L);
        int submitted = 40;
        int accepted = 0;
        for (int i = 0; i < submitted; i++) {
            if (writer.submit(frame(i))) {
                accepted++;
            }
        }
        FrameWriter.Summary summary = writer.finish(5000L);
        assertEquals(accepted, summary.written() + summary.failed());
        assertEquals(submitted, summary.written() + summary.failed() + summary.dropped());
    }

    @Test
    void rejectsFramesAfterFinish(@TempDir Path directory) throws IOException {
        Path frames = Files.createDirectories(directory.resolve("frames"));
        FrameWriter writer = new FrameWriter(frames, directory.resolve("frames.csv"),
                4, "png", 1.0f, 0L);
        writer.finish(5000L);
        assertFalse(writer.submit(frame(1L)));
    }
}
