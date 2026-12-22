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
import java.util.Locale;

/**
 * Owns the recording state machine: idle, recording, and the GUI pause rule.
 *
 * <p>A frame is captured only when a session is active, no GUI screen is open
 * (inventory, chat, pause...), and the capture clock allows it. Opening a GUI
 * never stops the session; it just stops adding frames, and the numbering stays
 * continuous, so GUI time is excised from the final video.</p>
 *
 * <p>Loop detection: the first captured frame becomes the anchor, and the mod
 * keeps recording until a frame is both structurally close to it (configured
 * percentage within tolerance) and no further from it than roughly one normal
 * frame step (learned from the recording itself). That prevents the early
 * false stop a plain similarity check produces on a slowly drifting scene.
 * The matching frame is not saved, so the sequence loops cleanly.</p>
 */
public final class RecordingController {
    private static final CaptureClock CLOCK = new CaptureClock();
    private static final long FINISH_TIMEOUT_MILLIS = 5000L;
    private static final long STATUS_INTERVAL_MILLIS = 1000L;

    private static volatile RecordingSession session;
    private static volatile RecorderSettings settings;
    private static LoopMatcher matcher = new LoopMatcher();
    private static long loopStartMillis;
    private static long lastStatusMillis;
    private static double bestMatchPercent;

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
            lastStatusMillis = 0L;
            bestMatchPercent = 0.0;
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
            matcher.observeMotion(thumbnail);
            if (!matcher.hasAnchor()) {
                matcher.setAnchor(thumbnail);
            } else if (System.currentTimeMillis() - loopStartMillis
                    >= current.loopWarmupSeconds * 1000L) {
                LoopMatcher.Match match = matcher.evaluate(thumbnail,
                        current.loopMatchPercent, current.loopCellTolerance, current.loopMatchRatio);
                bestMatchPercent = Math.max(bestMatchPercent, match.percent());
                showStatus(match);
                if (match.matched()) {
                    message(new TextComponentTranslation("viewrecorder.loop_found"));
                    stop();
                    return;
                }
            }
        }
        active.submit(frame);
    }

    private static void showStatus(LoopMatcher.Match match) {
        long now = System.currentTimeMillis();
        if (now - lastStatusMillis < STATUS_INTERVAL_MILLIS) {
            return;
        }
        lastStatusMillis = now;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player != null) {
            minecraft.player.sendStatusMessage(new TextComponentTranslation(
                    "viewrecorder.match_status",
                    String.format(Locale.ROOT, "%.1f", match.percent()),
                    String.format(Locale.ROOT, "%.2f", match.meanDiff()),
                    String.format(Locale.ROOT, "%.2f", match.baseline())), true);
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
