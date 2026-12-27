package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.Vips;
import io.github.jinahya.vips.api.stereotype.ImageContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.argb;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.decode;
import static io.github.jinahya.vips.api.stereotype.intrinsic.TestImages.framed;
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

    private static final int GREEN = 0x00FF00;

    private static final int WHITE = 0xFFFFFF;

    private static int rgb(final BufferedImage image, final int x, final int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    private static int alpha(final BufferedImage image, final int x, final int y) {
        return image.getRGB(x, y) >>> 24;
    }

    private static int red(final int rgb) {
        return (rgb >> 16) & 0xFF;
    }

    private static int green(final int rgb) {
        return (rgb >> 8) & 0xFF;
    }

    private static int blue(final int rgb) {
        return rgb & 0xFF;
    }

    /**
     * Reads the specified header fields of an encoded image with libvips (for what ImageIO can't decode, e.g. CMYK).
     */
    private static List<Integer> header(final byte[] bytes, final String... names) {
        final var values = new ArrayList<Integer>();
        Vips.run(arena -> {
            final var image = VImage.newFromBytes(arena, bytes);
            for (final var name : names) {
                values.add(image.getInt(name));
            }
        });
        return values;
    }

    private static boolean hasIccProfile(final byte[] bytes) {
        final var has = new boolean[1];
        Vips.run(arena -> has[0] = VImage.newFromBytes(arena, bytes).getFields().contains("icc-profile-data"));
        return has[0];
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
            final var image = only(new RotateOperationType(service).apply(id, new Rotate(angle, null, null, null)));
            assertThat(image.getWidth()).as("angle %s", angle).isEqualTo(186);
            assertThat(image.getHeight()).as("angle %s", angle).isEqualTo(399);
        }
    }

    @Test
    void rotate_halfTurn_swapsLeftAndRight() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new RotateOperationType(service).apply(id, new Rotate(180, null, null, null)));
        assertThat(rgb(image, 0, 0)).isEqualTo(BLUE);
        assertThat(rgb(image, 99, 0)).isEqualTo(RED);
    }

    @Test
    void rotate_otherAngles_enlargeTheCanvas() throws Exception {
        final var id = store(resource("wide.jpg"), "image/jpeg", "wide.jpg"); // 399x186
        final var image = only(new RotateOperationType(service).apply(id, new Rotate(45, null, null, null)));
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

    // ------------------------------------------------------------------------------------------------- output formats
    @Test
    void convert_toTiff() throws Exception {
        final var ids = new ConvertOperationType(service).apply(tall(), new Convert("image/tiff", null));
        assertThat(service.stored(ids.getFirst()).filename()).isEqualTo("tall.tif");
        final var image = only(ids);
        assertThat(image.getWidth()).isEqualTo(400);
        assertThat(image.getHeight()).isEqualTo(687);
    }

    @Test
    void convert_toAvifAndHeif() throws Exception {
        final var id = tall();
        for (final var format : List.of("image/avif", "image/heif")) {
            final var ids = new ConvertOperationType(service).apply(id, new Convert(format, 50));
            final var bytes = service.stored(ids.getFirst()).bytes();
            // an ISO-BMFF 'ftyp' box; libvips can't load it back while heifload is blocked as untrusted
            assertThat(new String(bytes, 4, 4, StandardCharsets.ISO_8859_1)).as(format).isEqualTo("ftyp");
            assertThat(service.stored(ids.getFirst()).type()).isEqualTo(format);
        }
    }

    // -------------------------------------------------------------------------------------------------------- pad
    @Test
    void pad_addsMargins_ofTheBackground() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new PadOperationType(service).apply(
                id, new Pad(10, 20, 30, 40, null, "#00FF00", null, null)));
        assertThat(image.getWidth()).isEqualTo(160);
        assertThat(image.getHeight()).isEqualTo(90);
        assertThat(rgb(image, 0, 0)).isEqualTo(GREEN);
        assertThat(rgb(image, 40, 10)).isEqualTo(RED);
        assertThat(rgb(image, 139, 59)).isEqualTo(BLUE);
        assertThat(rgb(image, 159, 89)).isEqualTo(GREEN);
    }

    @Test
    void pad_translucentBackground_addsAlpha() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new PadOperationType(service).apply(
                id, new Pad(5, 5, 5, 5, null, "#00000000", null, null)));
        assertThat(alpha(image, 0, 0)).isZero();
        assertThat(alpha(image, 50, 25)).isEqualTo(255);
    }

    @Test
    void pad_mirror() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new PadOperationType(service).apply(
                id, new Pad(null, null, null, 10, Extend.MIRROR, null, null, null)));
        assertThat(image.getWidth()).isEqualTo(110);
        assertThat(rgb(image, 0, 0)).isEqualTo(RED);
    }

    @Test
    void pad_fails_beyondTheMaximumDimension() throws Exception {
        final var id = store(png(8000, 10), "image/png", null);
        assertThatThrownBy(() -> new PadOperationType(service).apply(
                id, new Pad(null, 100, null, 100, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("8192");
    }

    // ----------------------------------------------------------------------------------------------------- canvas
    @Test
    void canvas_placesTheImage_byGravity() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new CanvasOperationType(service).apply(
                id, new Canvas(200, 200, Gravity.SOUTH_EAST, null, "#FFFFFF", null, null)));
        assertThat(image.getWidth()).isEqualTo(200);
        assertThat(image.getHeight()).isEqualTo(200);
        assertThat(rgb(image, 0, 0)).isEqualTo(WHITE);
        assertThat(rgb(image, 100, 150)).isEqualTo(RED);
        assertThat(rgb(image, 199, 199)).isEqualTo(BLUE);
    }

    @Test
    void canvas_smallerThanTheImage_cuts() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new CanvasOperationType(service).apply(
                id, new Canvas(50, 50, null, null, null, null, null))); // centre: x 25..74 of the image
        assertThat(image.getWidth()).isEqualTo(50);
        assertThat(rgb(image, 0, 0)).isEqualTo(RED);
        assertThat(rgb(image, 49, 0)).isEqualTo(BLUE);
    }

    // ---------------------------------------------------------------------------------------------------- flatten
    @Test
    void flatten_removesTheAlpha_overWhiteByDefault() throws Exception {
        final var id = store(argb(20, 10, 0x00000000), "image/png", null); // fully transparent
        final var image = only(new FlattenOperationType(service).apply(id, new Flatten(null, null, null)));
        assertThat(image.getColorModel().hasAlpha()).isFalse();
        assertThat(rgb(image, 0, 0)).isEqualTo(WHITE);
    }

    @Test
    void flatten_overTheBackground() throws Exception {
        final var id = store(argb(20, 10, 0x80FF0000), "image/png", null); // half-transparent red
        final var image = only(new FlattenOperationType(service).apply(id, new Flatten("#0000FF", null, null)));
        final var rgb = rgb(image, 0, 0);
        assertThat(red(rgb)).isCloseTo(128, within(2));
        assertThat(green(rgb)).isZero();
        assertThat(blue(rgb)).isCloseTo(127, within(2));
    }

    // ------------------------------------------------------------------------------------------------------- trim
    @Test
    void trim_cutsTheBorders() throws Exception {
        final var id = store(framed(100, 50, 30, 20, 20, 10), "image/png", null);
        final var image = only(new TrimOperationType(service).apply(id, new Trim(null, null, null, null)));
        assertThat(image.getWidth()).isEqualTo(20);
        assertThat(image.getHeight()).isEqualTo(10);
        assertThat(rgb(image, 0, 0)).isEqualTo(RED);
    }

    @Test
    void trim_allBackground_keepsTheImage() throws Exception {
        final var id = store(framed(100, 50, 0, 0, 0, 0), "image/png", null);
        final var image = only(new TrimOperationType(service).apply(id, new Trim(null, "#FFFFFF", null, null)));
        assertThat(image.getWidth()).isEqualTo(100);
        assertThat(image.getHeight()).isEqualTo(50);
    }

    // ------------------------------------------------------------------------------------------------ colourspace
    @Test
    void colourspace_cmyk_inJpeg() throws Exception {
        final var ids = new ColourspaceOperationType(service).apply(
                tall(), new Colourspace(Colourspace.Space.CMYK, null, null));
        final var bytes = service.stored(ids.getFirst()).bytes();
        assertThat(header(bytes, "bands")).containsExactly(4);
        assertThat(hasIccProfile(bytes)).isTrue();
    }

    @Test
    void colourspace_rgb16_inPng() throws Exception {
        final var image = only(new ColourspaceOperationType(service).apply(
                tall(), new Colourspace(Colourspace.Space.RGB16, "image/png", null)));
        assertThat(image.getColorModel().getComponentSize(0)).isEqualTo(16);
    }

    // -------------------------------------------------------------------------------------------------------- icc
    @Test
    void icc_p3_attachesTheProfile_whichLaterOperationsKeep() throws Exception {
        final var ids = new IccOperationType(service).apply(tall(), new Icc(Icc.Profile.P3, null, null, null));
        assertThat(hasIccProfile(service.stored(ids.getFirst()).bytes())).isTrue();
        // savers keep the ICC profile (only), so a later operation keeps the colours right
        final var resized = new ResizeOperationType(service).apply(
                ids.getFirst(), new Resize(0.5, null, null, null, null));
        assertThat(hasIccProfile(service.stored(resized.getFirst()).bytes())).isTrue();
    }

    @Test
    void icc_withEveryIntent() throws Exception {
        final var id = tall();
        for (final var intent : Icc.Intent.values()) {
            final var image = only(new IccOperationType(service).apply(
                    id, new Icc(Icc.Profile.SRGB, intent, null, null)));
            assertThat(image.getWidth()).as("intent %s", intent).isEqualTo(400);
        }
    }

    // ----------------------------------------------------------------------------------------------------- adjust
    @Test
    void adjust_neutral_keepsTheColours() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new AdjustOperationType(service).apply(
                id, new Adjust(null, null, null, null, null, null, null)));
        assertThat(rgb(image, 0, 0)).isEqualTo(RED);
        assertThat(rgb(image, 99, 0)).isEqualTo(BLUE);
    }

    @Test
    void adjust_brightnessZero_isBlack_contrastZero_isMiddleGrey() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var dark = only(new AdjustOperationType(service).apply(
                id, new Adjust(0d, null, null, null, null, null, null)));
        assertThat(rgb(dark, 0, 0)).isZero();
        final var flat = only(new AdjustOperationType(service).apply(
                id, new Adjust(null, 0d, null, null, null, null, null)));
        assertThat(rgb(flat, 0, 0)).isEqualTo(rgb(flat, 99, 0)).isEqualTo(0x808080);
    }

    @Test
    void adjust_saturationZero_isGrey_hue_rotates() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var grey = rgb(only(new AdjustOperationType(service).apply(
                id, new Adjust(null, null, 0d, null, null, null, null))), 0, 0);
        assertThat(red(grey)).isCloseTo(green(grey), within(3)).isCloseTo(blue(grey), within(3));
        final var rotated = rgb(only(new AdjustOperationType(service).apply(
                id, new Adjust(null, null, null, 180d, null, null, null))), 0, 0); // red's opposite
        assertThat(red(rotated)).isLessThan(green(rotated));
        assertThat(red(rotated)).isLessThan(blue(rotated));
    }

    @Test
    void adjust_gamma_brightensTheMidTones_keepsAlpha() throws Exception {
        final var id = store(argb(10, 10, 0x80808080), "image/png", null);
        final var image = only(new AdjustOperationType(service).apply(
                id, new Adjust(null, null, null, null, 2d, null, null)));
        assertThat(red(rgb(image, 0, 0))).isGreaterThan(0x90);
        assertThat(alpha(image, 0, 0)).isEqualTo(0x80);
    }

    // ----------------------------------------------------------------------------------------------------- invert
    @Test
    void invert_keepsAlpha() throws Exception {
        final var id = store(argb(10, 10, 0x80FF0000), "image/png", null);
        final var image = only(new InvertOperationType(service).apply(id, new Invert(null, null)));
        assertThat(rgb(image, 0, 0)).isEqualTo(0x00FFFF);
        assertThat(alpha(image, 0, 0)).isEqualTo(0x80);
    }

    // -------------------------------------------------------------------------------------------------- composite
    @Test
    void composite_drawsTheOverlay_byGravityAndOffset() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var overlay = store(argb(10, 10, 0xFF00FF00), "image/png", null);
        final var image = only(new CompositeOperationType(service).apply(
                id, new Composite(overlay, Gravity.SOUTH_EAST, -5, null, null, null, null, null)));
        assertThat(image.getWidth()).isEqualTo(100);
        assertThat(image.getColorModel().hasAlpha()).isFalse();
        assertThat(rgb(image, 85, 45)).isEqualTo(GREEN);
        assertThat(rgb(image, 94, 49)).isEqualTo(GREEN);
        assertThat(rgb(image, 96, 49)).isEqualTo(BLUE);
    }

    @Test
    void composite_withOpacity() throws Exception {
        final var id = store(argb(20, 20, 0xFFFFFFFF), "image/png", null);
        final var overlay = store(png(20, 20), "image/png", null); // black, no alpha
        final var image = only(new CompositeOperationType(service).apply(
                id, new Composite(overlay, null, null, null, 0.5, null, null, null)));
        assertThat(red(rgb(image, 10, 10))).isCloseTo(128, within(2));
        assertThat(alpha(image, 10, 10)).isEqualTo(255);
    }

    @Test
    void composite_fails_withoutTheOverlay() throws Exception {
        final var id = tall();
        assertThatThrownBy(() -> new CompositeOperationType(service).apply(
                id, new Composite("missing", null, null, null, null, null, null, null)))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("missing");
    }

    // ------------------------------------------------------------------------------------------- rotate background
    @Test
    void rotate_otherAngles_fillTheCorners_withTheBackground() throws Exception {
        final var id = store(halves(100, 50), "image/png", null);
        final var image = only(new RotateOperationType(service).apply(id, new Rotate(30, "#00FF00", null, null)));
        assertThat(rgb(image, 0, 0)).isEqualTo(GREEN);
    }
}
