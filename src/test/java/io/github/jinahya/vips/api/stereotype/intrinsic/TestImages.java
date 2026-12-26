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
