package com.viewrecorder.core;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrameEncoderTest {
    @Test
    void buildsImageFromArgbPixels() {
        int[] pixels = {0xFF112233, 0xFF445566, 0xFF778899, 0xFFFFFFFF};
        BufferedImage image = FrameEncoder.toBufferedImage(2, 2, pixels);
        assertEquals(0xFF112233, image.getRGB(0, 0));
        assertEquals(0xFF445566, image.getRGB(1, 0));
        assertEquals(0xFF778899, image.getRGB(0, 1));
        assertEquals(0xFFFFFFFF, image.getRGB(1, 1));
    }

    @Test
    void pngRoundTripIsExact() throws IOException {
        int[] pixels = {0xFF112233, 0xFF445566, 0xFF778899, 0xFFFFFFFF};
        BufferedImage image = FrameEncoder.toBufferedImage(2, 2, pixels);
        byte[] encoded = FrameEncoder.encode(image, "png", 1.0f);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(encoded));
        assertNotNull(decoded);
        assertEquals(image.getRGB(0, 0), decoded.getRGB(0, 0));
        assertEquals(image.getRGB(1, 1), decoded.getRGB(1, 1));
    }

    @Test
    void jpegEncodesAndDecodesWithinTolerance() throws IOException {
        int[] pixels = new int[64];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = 0xFF808080;
        }
        BufferedImage image = FrameEncoder.toBufferedImage(8, 8, pixels);
        byte[] encoded = FrameEncoder.encode(image, "jpg", 0.95f);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(encoded));
        assertNotNull(decoded);
        int grey = decoded.getRGB(4, 4) & 0xFF;
        assertTrue(Math.abs(grey - 0x80) < 24, "grey drifted to " + grey);
    }

    @Test
    void unknownFormatFallsBackToJpeg() throws IOException {
        BufferedImage image = FrameEncoder.toBufferedImage(2, 2, new int[]{0xFFFFFFFF, 0, 0, 0});
        byte[] encoded = FrameEncoder.encode(image, "bmp", 0.9f);
        assertTrue(encoded.length > 0);
        assertNotNull(ImageIO.read(new ByteArrayInputStream(encoded)));
    }
}
