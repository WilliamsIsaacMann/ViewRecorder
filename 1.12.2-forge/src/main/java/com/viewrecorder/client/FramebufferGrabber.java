package com.viewrecorder.client;

import com.viewrecorder.core.CapturedFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

/**
 * Reads the finished frame from the main framebuffer.
 *
 * <p>No framebuffer binding is touched: at {@code RenderTickEvent.END} the main
 * framebuffer is still bound (verified from the Forge 1.12.x patch of
 * {@code Minecraft.runGameLoop}, where the unbind/blit/swap happen after the
 * event). Rows are read bottom-up by OpenGL and flipped into top-down order,
 * and the result is copied into a plain Java array so the writer thread never
 * sees the reused native scratch buffer.</p>
 */
public final class FramebufferGrabber {
    private static ByteBuffer scratch;

    public static CapturedFrame grab() {
        Minecraft minecraft = Minecraft.getMinecraft();
        Framebuffer framebuffer = minecraft.getFramebuffer();
        if (framebuffer == null) {
            return null;
        }
        int width = framebuffer.framebufferWidth;
        int height = framebuffer.framebufferHeight;
        if (width <= 0 || height <= 0) {
            return null;
        }

        int required = width * height * 4;
        if (scratch == null || scratch.capacity() < required) {
            scratch = BufferUtils.createByteBuffer(required);
        }
        scratch.clear();

        int previousAlignment = GL11.glGetInteger(GL11.GL_PACK_ALIGNMENT);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, scratch);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, previousAlignment);

        int[] argb = new int[width * height];
        for (int y = 0; y < height; y++) {
            int sourceRow = (height - 1 - y) * width;
            int targetRow = y * width;
            for (int x = 0; x < width; x++) {
                int i = (sourceRow + x) << 2;
                int r = scratch.get(i) & 0xFF;
                int g = scratch.get(i + 1) & 0xFF;
                int b = scratch.get(i + 2) & 0xFF;
                argb[targetRow + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        return new CapturedFrame(width, height, argb, System.currentTimeMillis());
    }

    private FramebufferGrabber() {
    }
}
