package com.viewrecorder.client;

import com.viewrecorder.core.CaptureClock;
import com.viewrecorder.core.FrameWriter;
import com.viewrecorder.core.RecorderSettings;
import com.viewrecorder.core.RecordingSession;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;

/**
 * Owns the recording state machine: idle, recording, and the GUI pause rule.
 *
 * <p>A frame is captured only when a session is active, no {@code Screen} is
 * open (inventory, chat, pause...), and the capture clock allows it. Opening a
 * GUI never stops the session; it just stops adding frames, and the numbering
 * stays continuous, so the GUI time is excised from the final video.</p>
 *
 * <p>The session fields are volatile because the JVM shutdown hook finishes the
 * recording from a different thread than the game thread.</p>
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
        Minecraft minecraft = Minecraft.getInstance();
        RecorderSettings current = settings();
        try {
            session = RecordingSession.open(current, minecraft.gameDirectory.toPath(),
                    minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(),
                    Util.getMillis());
            CLOCK.reset();
            message(Component.translatable("viewrecorder.started",
                    current.captureFps, current.imageFormat));
        } catch (IOException failure) {
            session = null;
            message(Component.translatable("viewrecorder.error", String.valueOf(failure.getMessage())));
        }
    }

    private static synchronized void stop() {
        RecordingSession finished = session;
        session = null;
        if (finished == null) {
            return;
        }
        FrameWriter.Summary summary = finished.finish(FINISH_TIMEOUT_MILLIS, Util.getMillis());
        message(Component.translatable("viewrecorder.stopped",
                summary.written(), summary.dropped()));
    }

    /** Called at the end of every rendered frame; cheap when not recording. */
    public static void onFrameRendered() {
        RecordingSession active = session;
        if (active == null) {
            return;
        }
        if (Minecraft.getInstance().screen != null) {
            return;
        }
        if (CLOCK.shouldCapture(Util.getMillis(), settings().captureFps)) {
            active.submit(FramebufferGrabber.grab());
        }
    }

    /** Drains the writer when the game exits; no Minecraft state is touched. */
    public static synchronized void shutdown() {
        RecordingSession active = session;
        session = null;
        if (active != null) {
            active.finish(FINISH_TIMEOUT_MILLIS, Util.getMillis());
        }
    }

    private static RecorderSettings settings() {
        RecorderSettings current = settings;
        if (current == null) {
            current = RecorderSettings.load(FMLPaths.CONFIGDIR.get());
            settings = current;
        }
        return current;
    }

    private static void message(Component text) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(text, false);
        }
    }

    private RecordingController() {
    }
}
