package com.viewrecorder.client;

import com.viewrecorder.core.CaptureClock;
import com.viewrecorder.core.CapturedFrame;
import com.viewrecorder.core.FrameWriter;
import com.viewrecorder.core.LoopMatcher;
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
 *
 * <p>Loop detection: the first captured frame becomes the anchor. After the
 * warm-up, every frame is compared against it; when almost all thumbnail cells
 * match, the recording stops automatically and the matching frame is NOT saved,
 * so the last saved frame leads straight back into the first one.</p>
 */
public final class RecordingController {
    private static final CaptureClock CLOCK = new CaptureClock();
    private static final long FINISH_TIMEOUT_MILLIS = 5000L;

    private static volatile RecordingSession session;
    private static volatile RecorderSettings settings;
    private static LoopMatcher matcher = new LoopMatcher();
    private static long loopStartMillis;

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
            session = RecordingSession.open(current, minecraft.gameDir.toPath(),
                    minecraft.getFramebuffer().framebufferWidth,
                    minecraft.getFramebuffer().framebufferHeight,
                    System.currentTimeMillis());
            CLOCK.reset();
            matcher = new LoopMatcher();
            loopStartMillis = System.currentTimeMillis();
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

    /**
     * Called from the capture hook of the rendered frame.
     *
     * @param withHud true at the end of the frame (HUD included), false right
     *                before the HUD is drawn (world + hand only)
     */
    public static void onFrameRendered(boolean withHud) {
        RecordingSession active = session;
        if (active == null) {
            return;
        }
        RecorderSettings current = settings();
        if (withHud != current.captureHud) {
            return;
        }
        if (Minecraft.getMinecraft().currentScreen != null) {
            return;
        }
        if (!CLOCK.shouldCapture(System.currentTimeMillis(), current.captureFps)) {
            return;
        }
        CapturedFrame frame = FramebufferGrabber.grab();
        if (frame == null) {
            return;
        }
        if (current.loopAutoStop) {
            int[] thumbnail = LoopMatcher.thumbnail(frame.pixels(), frame.width(), frame.height());
            if (!matcher.hasAnchor()) {
                matcher.setAnchor(thumbnail);
            } else if (System.currentTimeMillis() - loopStartMillis
                    >= current.loopWarmupSeconds * 1000L
                    && matcher.matches(thumbnail, current.loopMatchPercent)) {
                message(new TextComponentTranslation("viewrecorder.loop_found"));
                stop();
                return;
            }
        }
        active.submit(frame);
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
                    new File(Minecraft.getMinecraft().gameDir, "config").toPath());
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
