package io.github.jinahya.vips.api.stereotype.intrinsic;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;

import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.decode;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.resource;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the real test images, so a missing or corrupted one fails here, not as a confusing IT failure.
 */
class TestImagesTest {

    @ParameterizedTest
    @CsvSource({"wide.jpg, 399, 186", "portrait.jpg, 400, 521", "tall.jpg, 400, 687"})
    void resources_areTheExpectedImages(final String name, final int width, final int height) throws IOException {
        final var image = decode(resource(name));
        assertThat(image.getWidth()).isEqualTo(width);
        assertThat(image.getHeight()).isEqualTo(height);
    }
}
