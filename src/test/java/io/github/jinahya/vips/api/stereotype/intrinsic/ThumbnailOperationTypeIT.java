package io.github.jinahya.vips.api.stereotype.intrinsic;

import io.github.jinahya.vips.api.stereotype.ImageContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;

import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.decode;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.png;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.resource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Tests {@link ThumbnailOperationType} with libvips. Run for real with {@code docker compose run --rm it}; skipped
 * where libvips is missing.
 */
@EnabledIf("io.github.jinahya.vips.api.Libvips#available")
class ThumbnailOperationTypeIT {

    // ---------------------------------------------------------------------------------------------- needs libvips
    @Test
    void apply_fitsTheWidth_keepingTheAspectRatio() throws Exception {
        final var service = new InMemoryImageService();
        final var source = png(800, 600);
        final var sourceId = service.create(
                new ImageContent("image/png", (long) source.length, "photo.png", new ByteArrayInputStream(source)));
        final var results = new ThumbnailOperationType(service)
                .apply(sourceId, new Thumbnail(200, null, null, null, null, null));
        assertThat(results).hasSize(1);
        final var stored = service.stored(results.getFirst());
        assertThat(stored.type()).isEqualTo("image/png"); // the source's format
        assertThat(stored.filename()).isEqualTo("photo.png");
        final var thumbnail = decode(stored.bytes());
        assertThat(thumbnail.getWidth()).isEqualTo(200);
        assertThat(thumbnail.getHeight()).isEqualTo(150);
    }

    @Test
    void apply_cropsToTheBox_inTheRequestedFormat() throws Exception {
        final var service = new InMemoryImageService();
        final var source = png(800, 600);
        final var sourceId = service.create(
                new ImageContent("image/png", (long) source.length, "photo.png", new ByteArrayInputStream(source)));
        final var results = new ThumbnailOperationType(service)
                .apply(sourceId, new Thumbnail(200, 200, null, Thumbnail.Crop.CENTRE, "image/jpeg", 80));
        final var stored = service.stored(results.getFirst());
        assertThat(stored.type()).isEqualTo("image/jpeg");
        assertThat(stored.filename()).isEqualTo("photo.jpg");
        final var thumbnail = decode(stored.bytes());
        assertThat(thumbnail.getWidth()).isEqualTo(200);
        assertThat(thumbnail.getHeight()).isEqualTo(200);
    }

    @Test
    void apply_neverUpsizes_byDefault() throws Exception {
        final var service = new InMemoryImageService();
        final var source = png(100, 50);
        final var sourceId = service.create(
                new ImageContent("image/png", (long) source.length, null, new ByteArrayInputStream(source)));
        final var results = new ThumbnailOperationType(service)
                .apply(sourceId, new Thumbnail(400, null, null, null, null, null));
        final var thumbnail = decode(service.stored(results.getFirst()).bytes());
        assertThat(thumbnail.getWidth()).isEqualTo(100);
        assertThat(thumbnail.getHeight()).isEqualTo(50);
    }

    @ParameterizedTest
    @CsvSource({"wide.jpg, 399, 186", "portrait.jpg, 400, 521", "tall.jpg, 400, 687"})
    void apply_realImage_fitsTheWidth_keepingTheAspectRatio(final String name, final int width, final int height)
            throws Exception {
        final var service = new InMemoryImageService();
        final var source = resource(name);
        final var sourceId = service.create(
                new ImageContent("image/jpeg", (long) source.length, name, new ByteArrayInputStream(source)));
        final var results = new ThumbnailOperationType(service)
                .apply(sourceId, new Thumbnail(100, null, null, null, null, null));
        final var stored = service.stored(results.getFirst());
        assertThat(stored.type()).isEqualTo("image/jpeg"); // the source's format
        assertThat(stored.filename()).isEqualTo(name);
        final var thumbnail = decode(stored.bytes());
        assertThat(thumbnail.getWidth()).isEqualTo(100);
        assertThat(thumbnail.getHeight()).isCloseTo(Math.round(height * 100f / width), within(1));
    }

    @ParameterizedTest
    @CsvSource({"wide.jpg, wide.png", "portrait.jpg, portrait.png", "tall.jpg, tall.png"})
    void apply_realImage_cropsToASquare_asPng(final String name, final String expectedFilename) throws Exception {
        final var service = new InMemoryImageService();
        final var source = resource(name);
        final var sourceId = service.create(
                new ImageContent(null, (long) source.length, name, new ByteArrayInputStream(source)));
        final var results = new ThumbnailOperationType(service)
                .apply(sourceId, new Thumbnail(128, 128, null, Thumbnail.Crop.ATTENTION, "image/png", null));
        final var stored = service.stored(results.getFirst());
        assertThat(stored.type()).isEqualTo("image/png");
        assertThat(stored.filename()).isEqualTo(expectedFilename);
        final var thumbnail = decode(stored.bytes());
        assertThat(thumbnail.getWidth()).isEqualTo(128);
        assertThat(thumbnail.getHeight()).isEqualTo(128);
    }
}
