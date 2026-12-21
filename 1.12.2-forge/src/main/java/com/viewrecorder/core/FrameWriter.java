package com.viewrecorder.core;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bounded producer/consumer frame writer.
 *
 * <p>The render thread only hands over owned pixel arrays; encoding and disk
 * I/O happen on one dedicated worker thread. When the queue is full the newest
 * frame is dropped instead of stalling rendering, and the drop is counted so
 * the metadata can report it honestly.</p>
 *
 * <p>Accounting invariant: for every submitted frame,
 * {@code written + failed + dropped == submitted}. Frames still queued when
 * {@link #finish} times out are counted as dropped rather than silently
 * abandoned.</p>
 */
public final class FrameWriter {

    /** Final counters for one recording. */
    public static final class Summary {
        private final int written;
        private final int dropped;
        private final int failed;
        private final boolean complete;

        Summary(int written, int dropped, int failed, boolean complete) {
            this.written = written;
            this.dropped = dropped;
            this.failed = failed;
            this.complete = complete;
        }

        public int written() {
            return this.written;
        }

        public int dropped() {
            return this.dropped;
        }

        public int failed() {
            return this.failed;
        }

        public boolean complete() {
            return this.complete;
        }
    }

    private final BlockingQueue<CapturedFrame> queue;
    private final Thread worker;
    private final Path framesDirectory;
    private final String format;
    private final float quality;
    private final long sessionStartMillis;
    private final BufferedWriter timestamps;
    private final AtomicInteger written = new AtomicInteger();
    private final AtomicInteger dropped = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    private volatile boolean stopping;

    public FrameWriter(Path framesDirectory, Path timestampFile, int queueCapacity,
                       String format, float quality, long sessionStartMillis) throws IOException {
        this.queue = new ArrayBlockingQueue<CapturedFrame>(queueCapacity);
        this.framesDirectory = framesDirectory;
        this.format = format;
        this.quality = quality;
        this.sessionStartMillis = sessionStartMillis;
        this.timestamps = Files.newBufferedWriter(timestampFile, StandardCharsets.UTF_8);
        this.timestamps.write("frame,timestampMs");
        this.timestamps.newLine();
        this.worker = new Thread(new Runnable() {
            @Override
            public void run() {
                FrameWriter.this.run();
            }
        }, "viewrecorder-writer");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    /** @return true when the frame was accepted; false when it was dropped. */
    public boolean submit(CapturedFrame frame) {
        if (this.stopping) {
            return false;
        }
        if (this.queue.offer(frame)) {
            return true;
        }
        this.dropped.incrementAndGet();
        return false;
    }

    /**
     * Stops accepting frames and waits for the queue to drain.
     *
     * @param timeoutMillis how long the caller is willing to wait
     * @return honest counters, with {@code complete=false} when the drain timed out
     */
    public Summary finish(long timeoutMillis) {
        this.stopping = true;
        try {
            this.worker.join(timeoutMillis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        boolean complete = !this.worker.isAlive();
        if (!complete) {
            this.worker.interrupt();
            while (this.queue.poll() != null) {
                this.dropped.incrementAndGet();
            }
        }
        return new Summary(this.written.get(), this.dropped.get(), this.failed.get(), complete);
    }

    private void run() {
        try {
            while (true) {
                CapturedFrame frame = this.queue.poll(50L, TimeUnit.MILLISECONDS);
                if (frame != null) {
                    write(frame);
                } else if (this.stopping) {
                    return;
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            try {
                this.timestamps.close();
            } catch (IOException ignored) {
                // Nothing useful can be done while the game is shutting down.
            }
        }
    }

    private void write(CapturedFrame frame) {
        int number = this.written.get() + 1;
        try {
            String name = String.format(Locale.ROOT, "%06d.%s", number, this.format);
            byte[] encoded = FrameEncoder.encode(
                    FrameEncoder.toBufferedImage(frame.width(), frame.height(), frame.pixels()),
                    this.format, this.quality);
            Files.write(this.framesDirectory.resolve(name), encoded);
            this.timestamps.write(number + "," + (frame.timestampMillis() - this.sessionStartMillis));
            this.timestamps.newLine();
            this.written.incrementAndGet();
        } catch (IOException | RuntimeException failure) {
            this.failed.incrementAndGet();
        }
    }
}
