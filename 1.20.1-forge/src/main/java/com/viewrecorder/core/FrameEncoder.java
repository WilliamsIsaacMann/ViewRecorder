package com.viewrecorder.core;

/**
 * Converts raw framebuffer pixels into writable images and encodes them as
 * PNG or JPEG without any Minecraft dependency.
 *
 * <p>Raw pixels arrive from {@code NativeImage} as RGBA bytes read as
 * little-endian ints, i.e. {@code A<<24 | B<<16 | G<<8 | R}. Java images expect
 * {@code A<<24 | R<<16 | G<<8 | B}.</p>
 */
public final class FrameEncoder {
    private FrameEncoder() {
    }

    public static int[] toArgbPixels(int[] abgrPixels) {
        int[] argb = new int[abgrPixels.length];
        for (int i = 0; i < abgrPixels.length; i++) {
            int pixel = abgrPixels[i];
            argb[i] = (pixel & 0xFF00FF00)
                    | ((pixel & 0xFF) << 16)
                    | ((pixel >>> 16) & 0xFF);
        }
        return argb;
    }

    public static java.awt.image.BufferedImage toBufferedImage(int width, int height, int[] abgrPixels) {
        java.awt.image.BufferedImage image =
                new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, width, height, toArgbPixels(abgrPixels), 0, width);
        return image;
    }

    /** Encodes an image; {@code format} is "png" or "jpg". */
    public static byte[] encode(java.awt.image.BufferedImage image, String format, float quality)
            throws java.io.IOException {
        String normalized = "png".equalsIgnoreCase(format) ? "png" : "jpg";
        java.awt.image.BufferedImage writable = image;
        if ("jpg".equals(normalized) && image.getColorModel().hasAlpha()) {
            // The JPEG writer rejects images with an alpha channel; the framebuffer
            // is opaque anyway, so drop alpha into a plain RGB image.
            writable = new java.awt.image.BufferedImage(
                    image.getWidth(), image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
            writable.setRGB(0, 0, image.getWidth(), image.getHeight(),
                    image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth()),
                    0, image.getWidth());
        }
        java.util.Iterator<javax.imageio.ImageWriter> writers =
                javax.imageio.ImageIO.getImageWritersByFormatName(normalized);
        if (!writers.hasNext()) {
            throw new java.io.IOException("No ImageIO writer for " + normalized);
        }
        javax.imageio.ImageWriter writer = writers.next();
        javax.imageio.ImageWriteParam params = writer.getDefaultWriteParam();
        if (params.canWriteCompressed()) {
            params.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(Math.max(0.1f, Math.min(1.0f, quality)));
        }
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        try (javax.imageio.stream.ImageOutputStream output =
                     javax.imageio.ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new javax.imageio.IIOImage(writable, null, null), params);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
