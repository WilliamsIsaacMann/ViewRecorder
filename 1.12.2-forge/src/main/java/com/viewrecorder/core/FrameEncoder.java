package com.viewrecorder.core;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Builds writable images from ARGB pixel arrays and encodes them as PNG or
 * JPEG without any Minecraft dependency.
 */
public final class FrameEncoder {
    private FrameEncoder() {
    }

    public static BufferedImage toBufferedImage(int width, int height, int[] argbPixels) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, width, height, argbPixels, 0, width);
        return image;
    }

    /** Encodes an image; {@code format} is "png" or "jpg". */
    public static byte[] encode(BufferedImage image, String format, float quality)
            throws IOException {
        String normalized = "png".equalsIgnoreCase(format) ? "png" : "jpg";
        BufferedImage writable = image;
        if ("jpg".equals(normalized) && image.getColorModel().hasAlpha()) {
            // The JPEG writer rejects images with an alpha channel; the
            // framebuffer is opaque anyway, so drop alpha into a plain RGB image.
            writable = new BufferedImage(
                    image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            writable.setRGB(0, 0, image.getWidth(), image.getHeight(),
                    image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth()),
                    0, image.getWidth());
        }
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(normalized);
        if (!writers.hasNext()) {
            throw new IOException("No ImageIO writer for " + normalized);
        }
        ImageWriter writer = writers.next();
        ImageWriteParam params = writer.getDefaultWriteParam();
        if (params.canWriteCompressed()) {
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(Math.max(0.1f, Math.min(1.0f, quality)));
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(writable, null, null), params);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
