package io.github.jinahya.vips.api.stereotype.intrinsic;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VipsOutputsTest {

    @Test
    void format_requestedElseSupportedSourceElseJpeg() {
        assertThat(VipsOutputs.format("image/webp", "image/png")).isEqualTo("image/webp");
        assertThat(VipsOutputs.format(null, "image/png")).isEqualTo("image/png");
        assertThat(VipsOutputs.format(null, "image/heic")).isEqualTo("image/jpeg");
        assertThat(VipsOutputs.format(null, null)).isEqualTo("image/jpeg");
    }

    @Test
    void suffix_ofSupportedFormats() {
        assertThat(VipsOutputs.suffix("image/jpeg")).isEqualTo(".jpg");
        assertThat(VipsOutputs.suffix("image/avif")).isEqualTo(".avif");
        assertThat(VipsOutputs.suffix("image/heif")).isEqualTo(".heic");
        assertThat(VipsOutputs.suffix("image/tiff")).isEqualTo(".tif");
        assertThatThrownBy(() -> VipsOutputs.suffix("image/bmp")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void filename_replacesTheExtension_numberingSeveralOutputs() {
        assertThat(VipsOutputs.filename("IMG_0042.HEIC", ".jpg", 0, 1)).isEqualTo("IMG_0042.jpg");
        assertThat(VipsOutputs.filename("photo", ".png", 0, 1)).isEqualTo("photo.png");
        assertThat(VipsOutputs.filename(".hidden", ".png", 0, 1)).isEqualTo(".hidden.png");
        assertThat(VipsOutputs.filename(null, ".png", 0, 1)).isNull();
        assertThat(VipsOutputs.filename("page.jpg", ".jpg", 0, 3)).isEqualTo("page-1.jpg");
        assertThat(VipsOutputs.filename("page.jpg", ".jpg", 2, 3)).isEqualTo("page-3.jpg");
    }
}
