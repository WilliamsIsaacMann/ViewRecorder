package com.viewrecorder.client;

import com.viewrecorder.core.CaptureClock;
import com.viewrecorder.core.CapturedFrame;
import com.viewrecorder.core.FrameWriter;
import com.viewrecorder.core.RecorderSettings;
import com.viewrecorder.core.RecordingSession;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

import java.io.File;
import java.io.IOException;

/**
 * Owns the recording state machine: idle, recording, and the GUI pause rule.
 *
 * <p>A frame is captured only when a session is active, no GUI screen is open
 * (inventory, chat, pause...), and the capture clock allows it. Opening a GUI
 * never stops the session; it just stops adding frames, and the numbering stays
 * continuous, so GUI time is excised from the final video.</p>
 */
public final class RecordingController {
    private static final CaptureClock CLOCK = new CaptureClock();
    private static final long FINISH_TIMEOUT_MILLIS = 5000L;

    private static volatile RecordingSession session;
    private static volatile RecorderSettings settings;

    public static void toggle() {
        if (session == null) {
            start();
        } else {
            stop();
        }
    }

    private static synchronized void start() {
        Minecraft minecraft = Minecraft.getMinecraft();
        RecorderSettings current = settings();
        try {
            session = RecordingSession.open(current, minecraft.mcDataDir.toPath(),
                    minecraft.getFramebuffer().framebufferWidth,
                    minecraft.getFramebuffer().framebufferHeight,
                    System.currentTimeMillis());
            CLOCK.reset();
            message(new TextComponentTranslation("viewrecorder.started",
                    current.captureFps, current.imageFormat));
        } catch (IOException failure) {
            session = null;
            message(new TextComponentTranslation("viewrecorder.error",
                    String.valueOf(failure.getMessage())));
        }
    }

    private static synchronized void stop() {
        RecordingSession finished = session;
        session = null;
        if (finished == null) {
            return;
        }
        FrameWriter.Summary summary = finished.finish(FINISH_TIMEOUT_MILLIS, System.currentTimeMillis());
        message(new TextComponentTranslation("viewrecorder.stopped",
                summary.written(), summary.dropped()));
    }

    /** Called at the end of every rendered frame; cheap when not recording. */
    public static void onFrameRendered() {
        RecordingSession active = session;
        if (active == null) {
            return;
        }
        if (Minecraft.getMinecraft().currentScreen != null) {
            return;
        }
        if (CLOCK.shouldCapture(System.currentTimeMillis(), settings().captureFps)) {
            CapturedFrame frame = FramebufferGrabber.grab();
            if (frame != null) {
                active.submit(frame);
            }
        }
    }

    /** Drains the writer when the game exits; no Minecraft state is touched. */
    public static synchronized void shutdown() {
        RecordingSession active = session;
        session = null;
        if (active != null) {
            active.finish(FINISH_TIMEOUT_MILLIS, System.currentTimeMillis());
        }
    }

    private static RecorderSettings settings() {
        RecorderSettings current = settings;
        if (current == null) {
            current = RecorderSettings.load(
                    new File(Minecraft.getMinecraft().mcDataDir, "config").toPath());
            settings = current;
        }
        return current;
    }

    private static void message(ITextComponent text) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player != null) {
            minecraft.player.sendMessage(text);
        }
    }

    private RecordingController() {
    }
}
