package io.github.jinahya.vips.api.stereotype.intrinsic;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Objects;

/**
 * Images for tests: generated ones, and the real ones in {@code src/test/resources/images} (see its README).
 */
final class TestImages {

    static byte[] png(final int width, final int height) throws IOException {
        final var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }

    /**
     * Returns a PNG whose left half is red and right half is blue, to tell flips and rotations apart.
     */
    static byte[] halves(final int width, final int height) throws IOException {
        final var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, x < width / 2 ? 0xFF0000 : 0x0000FF);
            }
        }
        final var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    /**
     * Returns a PNG filled with the specified ARGB colour, with an alpha channel.
     */
    static byte[] argb(final int width, final int height, final int argb) throws IOException {
        final var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, argb);
            }
        }
        final var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    /**
     * Returns a white PNG with a red rectangle at the specified place, to test trimming.
     */
    static byte[] framed(final int width, final int height, final int left, final int top, final int w, final int h)
            throws IOException {
        final var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                final var inside = x >= left && x < left + w && y >= top && y < top + h;
                image.setRGB(x, y, inside ? 0xFF0000 : 0xFFFFFF);
            }
        }
        final var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    static BufferedImage decode(final byte[] bytes) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    static byte[] resource(final String name) throws IOException {
        try (var input = TestImages.class.getResourceAsStream("/images/" + name)) {
            return Objects.requireNonNull(input, () -> "no resource: /images/" + name).readAllBytes();
        }
    }

    private TestImages() {
        throw new AssertionError("instantiation is not allowed");
    }
}
