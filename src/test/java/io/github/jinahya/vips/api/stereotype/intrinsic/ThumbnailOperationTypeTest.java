package io.github.jinahya.vips.api.stereotype.intrinsic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;

import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.decode;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.resource;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the parts of {@link ThumbnailOperationType} that need no libvips; see {@link ThumbnailOperationTypeIT} for the
 * rest.
 */
class ThumbnailOperationTypeTest {

    // ------------------------------------------------------------------------------------------- no libvips needed
    @Test
    void format_requestedElseSupportedSourceElseJpeg() {
        assertThat(ThumbnailOperationType.format("image/webp", "image/png")).isEqualTo("image/webp");
        assertThat(ThumbnailOperationType.format(null, "image/png")).isEqualTo("image/png");
        assertThat(ThumbnailOperationType.format(null, "image/heic")).isEqualTo("image/jpeg");
        assertThat(ThumbnailOperationType.format(null, null)).isEqualTo("image/jpeg");
    }

    @Test
    void filename_replacesTheExtension() {
        assertThat(ThumbnailOperationType.filename("IMG_0042.HEIC", ".jpg")).isEqualTo("IMG_0042.jpg");
        assertThat(ThumbnailOperationType.filename("photo", ".png")).isEqualTo("photo.png");
        assertThat(ThumbnailOperationType.filename(".hidden", ".png")).isEqualTo(".hidden.png");
        assertThat(ThumbnailOperationType.filename(null, ".png")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"wide.jpg, 399, 186", "portrait.jpg, 400, 521", "tall.jpg, 400, 687"})
    void resources_areTheExpectedImages(final String name, final int width, final int height) throws IOException {
        final var image = decode(resource(name));
        assertThat(image.getWidth()).isEqualTo(width);
        assertThat(image.getHeight()).isEqualTo(height);
    }
}
