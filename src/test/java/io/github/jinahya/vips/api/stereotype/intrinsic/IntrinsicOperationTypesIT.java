package io.github.jinahya.vips.api.stereotype.intrinsic;

import io.github.jinahya.vips.api.stereotype.ImageContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.decode;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.halves;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.png;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.resource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/**
 * Tests the built-in operation types other than {@code thumbnail} (see {@link ThumbnailOperationTypeIT}) with libvips.
 * Run for real with {@code docker compose run --rm it}; skipped where libvips is missing.
 */
@EnabledIf("io.github.jinahya.vips.api.Libvips#available")
class IntrinsicOperationTypesIT {

    private static final int RED = 0xFF0000;

    private static final int BLUE = 0x0000FF;

    private static int rgb(final BufferedImage image, final int x, final int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    private final InMemoryImageService service = new InMemoryImageService();

    private String store(final byte[] bytes, final String type, final String filename) throws IOException {
        return service.create(new ImageContent(type, (long) bytes.length, filename, new ByteArrayInputStream(bytes)));
    }

    private String tall() throws IOException {
        return store(resource("tall.jpg"), "image/jpeg", "tall.jpg"); // 400x687
    }

    private BufferedImage only(final List<String> ids) throws IOException {
        assertThat(ids).hasSize(1);
        return decode(service.stored(ids.getFirst()).bytes());
    }

    // ---------------------------------------------------------------------------------------------------------- convert
    @Test
    void convert_keepsTheSize_inTheRequestedFormat() throws Exception {
        final var ids = new ConvertOperationType(service).apply(tall(), new Convert("image/png", null));
        final var stored = service.stored(ids.getFirst());
        assertThat(stored.type()).isEqualTo("image/png");
        assertThat(stored.filename()).isEqualTo("tall.png");
        final var image = only(ids);
        assertThat(image.getWidth()).isEqualTo(400);
        assertThat(image.getHeight()).isEqualTo(687);
    }

    // ----------------------------------------------------------------------------------------------------------- resize
    @Test
    void resize_scales() throws Exception {
        final var image = only(new ResizeOperationType(service).apply(
                tall(), new Resize(0.5, null, null, null, null)));
        assertThat(image.getWidth()).isEqualTo(200);
        assertThat(image.getHeight()).isCloseTo(344, within(1));
    }

    @Test
    void resize_scalesEachAxis() throws Exception {
        final var image = only(new ResizeOperationType(service).apply(
                tall(), new Resize(0.5, 0.25, Resize.Kernel.NEAREST, "image/png", null)));
        assertThat(image.getWidth()).isEqualTo(200);
        assertThat(image.getHeight()).isCloseTo(172, within(1));
    }

    @Test
    void resize_fails_beyondTheMaximumDimension() throws Exception {
        final var id = store(png(2000, 10), "image/png", null);
        assertThatThrownBy(() -> new ResizeOperationType(service).apply(id, new Resize(5, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("8192");
    }

    // ----------------------------------------------------------------------------------------------------------- rotate
    @Test
    void rotate_quarterTurns_swapTheSides() throws Exception {
        final var id = store(resource("wide.jpg"), "image/jpeg", "wide.jpg"); // 399x186
        for (final var angle : new double[] {90, -90, 270}) {
            final var image = only(new RotateOperationType(service).apply(id, new Rotate(angle, null, null)));
            assertThat(image.getWidth()).as("angle %s", angle).isEqualTo(186);
            assertThat(image.getHeight()).as("angle %s", angle).isEqualTo(399);
        }
    }

    @Test
    void rotate_halfTurn_swapsLeftAndRight() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new RotateOperationType(service).apply(id, new Rotate(180, null, null)));
        assertThat(rgb(image, 0, 0)).isEqualTo(BLUE);
        assertThat(rgb(image, 99, 0)).isEqualTo(RED);
    }

    @Test
    void rotate_otherAngles_enlargeTheCanvas() throws Exception {
        final var id = store(resource("wide.jpg"), "image/jpeg", "wide.jpg"); // 399x186
        final var image = only(new RotateOperationType(service).apply(id, new Rotate(45, null, null)));
        assertThat(image.getWidth()).isGreaterThan(399);
        assertThat(image.getHeight()).isGreaterThan(186);
    }

    // ------------------------------------------------------------------------------------------------------------- flip
    @Test
    void flip() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var horizontal = only(new FlipOperationType(service).apply(
                id, new Flip(Flip.Direction.HORIZONTAL, null, null)));
        assertThat(rgb(horizontal, 0, 0)).isEqualTo(BLUE);
        assertThat(rgb(horizontal, 99, 49)).isEqualTo(RED);
        final var vertical = only(new FlipOperationType(service).apply(
                id, new Flip(Flip.Direction.VERTICAL, null, null)));
        assertThat(rgb(vertical, 0, 0)).isEqualTo(RED);
        assertThat(rgb(vertical, 99, 49)).isEqualTo(BLUE);
    }

    // ------------------------------------------------------------------------------------------------------------- crop
    @Test
    void crop() throws Exception {
        final var image = only(new CropOperationType(service).apply(
                tall(), new Crop(10, 20, 100, 50, null, null)));
        assertThat(image.getWidth()).isEqualTo(100);
        assertThat(image.getHeight()).isEqualTo(50);
    }

    @Test
    void crop_fails_outsideTheImage() throws Exception {
        final var id = tall();
        assertThatThrownBy(() -> new CropOperationType(service).apply(id, new Crop(350, 0, 100, 50, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not inside the image (400x687)");
    }

    // -------------------------------------------------------------------------------------------------------- smartcrop
    @Test
    void smartcrop() throws Exception {
        final var id = store(resource("portrait.jpg"), "image/jpeg", "portrait.jpg"); // 400x521
        final var image = only(new SmartCropOperationType(service).apply(
                id, new SmartCrop(200, 200, null, null, null)));
        assertThat(image.getWidth()).isEqualTo(200);
        assertThat(image.getHeight()).isEqualTo(200);
    }

    @Test
    void smartcrop_fails_largerThanTheImage() throws Exception {
        final var id = tall();
        assertThatThrownBy(() -> new SmartCropOperationType(service).apply(
                id, new SmartCrop(401, 100, SmartCrop.Focus.CENTRE, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ------------------------------------------------------------------------------------------------------------ split
    @Test
    void split_topToBottom_lastHoldsTheRemainder() throws Exception {
        final var ids = new SplitOperationType(service).apply(tall(), new Split(200, null, null));
        assertThat(ids).hasSize(4);
        final var heights = new int[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            final var stored = service.stored(ids.get(i));
            assertThat(stored.filename()).isEqualTo("tall-" + (i + 1) + ".jpg");
            final var image = decode(stored.bytes());
            assertThat(image.getWidth()).isEqualTo(400);
            heights[i] = image.getHeight();
        }
        assertThat(heights).containsExactly(200, 200, 200, 87);
    }

    @Test
    void split_onePiece_whenNotTallerThanMaxHeight() throws Exception {
        final var ids = new SplitOperationType(service).apply(tall(), new Split(1000, null, null));
        assertThat(service.stored(ids.getFirst()).filename()).isEqualTo("tall.jpg");
        assertThat(only(ids).getHeight()).isEqualTo(687);
    }

    @Test
    void split_fails_beyondTheMaximumPieces() throws Exception {
        final var id = tall();
        assertThatThrownBy(() -> new SplitOperationType(service).apply(id, new Split(5, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("138 images");
    }

    // ------------------------------------------------------------------------------------------------ blur, sharpen
    @Test
    void blur_and_sharpen_keepTheSize() throws Exception {
        final var id = tall();
        for (final var image : List.of(
                only(new BlurOperationType(service).apply(id, new Blur(2, null, null))),
                only(new SharpenOperationType(service).apply(id, new Sharpen(null, null, null))),
                only(new SharpenOperationType(service).apply(id, new Sharpen(1.5, null, 90))))) {
            assertThat(image.getWidth()).isEqualTo(400);
            assertThat(image.getHeight()).isEqualTo(687);
        }
    }

    // -------------------------------------------------------------------------------------------------------- grayscale
    @Test
    void grayscale_removesTheColour() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new GrayscaleOperationType(service).apply(id, new Grayscale(null, null)));
        for (final var x : new int[] {0, 99}) {
            final var rgb = rgb(image, x, 25);
            assertThat((rgb >> 16) & 0xFF).isEqualTo((rgb >> 8) & 0xFF).isEqualTo(rgb & 0xFF);
        }
    }
}
