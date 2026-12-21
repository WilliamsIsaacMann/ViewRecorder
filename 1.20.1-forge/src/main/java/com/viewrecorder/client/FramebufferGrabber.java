package com.viewrecorder.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.viewrecorder.core.CapturedFrame;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/**
 * Reads the completed frame from the main render target.
 *
 * <p>{@code Screenshot.takeScreenshot} downloads the colour texture into a
 * {@link NativeImage}, flips it into the usual top-down orientation and hands
 * it back. The image owns off-heap memory, so its pixels are copied into a
 * plain int array and the image is closed immediately on the render thread.</p>
 */
public final class FramebufferGrabber {

    public static CapturedFrame grab() {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        NativeImage image = Screenshot.takeScreenshot(target);
        try {
            return new CapturedFrame(image.getWidth(), image.getHeight(),
                    image.getPixelsRGBA(), Util.getMillis());
        } finally {
            image.close();
        }
    }

    private FramebufferGrabber() {
    }
}
