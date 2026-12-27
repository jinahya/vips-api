package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsBandFormat;
import app.photofox.vipsffm.enums.VipsInterpretation;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.Arena;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Image helpers shared by the {@link VipsImageOperationType}s: colours, header fields and alpha handling. Call them
 * inside the {@code Vips.run} the images belong to.
 */
final class VipsImages {

    // ---------------------------------------------------------------------------------------------------------- header
    static int bands(final VImage image) {
        return Objects.requireNonNull(image.getInt("bands"), "bands");
    }

    static boolean is(final VImage image, final VipsInterpretation interpretation) {
        return Objects.equals(image.getInt("interpretation"), interpretation.getRawValue());
    }

    static boolean is16Bit(final VImage image) {
        return Objects.equals(image.getInt("format"), VipsBandFormat.FORMAT_USHORT.getRawValue());
    }

    static void checkDimensions(final int width, final int height) {
        if (width > OutputParameters.MAX_DIMENSION || height > OutputParameters.MAX_DIMENSION) {
            throw new IllegalArgumentException(
                    "the result (" + width + "x" + height + ") would exceed " + OutputParameters.MAX_DIMENSION
                    + " pixels on a side");
        }
    }

    // ---------------------------------------------------------------------------------------------------------- colour

    /**
     * Parses a colour matching {@link OutputParameters#COLOR_PATTERN} into red, green, blue and alpha, each
     * {@code 0..255}; the alpha is {@code 255} when not given.
     */
    static List<Double> rgba(final String color) {
        if (!color.matches(OutputParameters.COLOR_PATTERN)) {
            throw new IllegalArgumentException("not a colour: " + color);
        }
        final var bytes = HexFormat.of().parseHex(color.substring(1));
        final var rgba = new ArrayList<Double>(4);
        for (final var b : bytes) {
            rgba.add((double) (b & 0xFF));
        }
        if (rgba.size() == 3) {
            rgba.add(255d);
        }
        return rgba;
    }

    /**
     * Returns the specified image, with an (opaque) alpha band added when the specified colour is translucent and the
     * image has no alpha, so that the colour's alpha can be used.
     */
    static VImage alphaFor(final VImage image, final @Nullable String color) {
        if (color != null && rgba(color).get(3) < 255 && !image.hasAlpha()) {
            return addAlpha(image);
        }
        return image;
    }

    /**
     * Returns the specified colour as one value per band of the specified image (e.g. a {@code background} option):
     * grey for one or two bands, RGB otherwise, plus the alpha when the image has one; scaled for 16-bit images.
     *
     * @throws IllegalArgumentException if the image is CMYK.
     */
    static List<Double> pixel(final VImage image, final String color) {
        if (is(image, VipsInterpretation.INTERPRETATION_CMYK)) {
            throw new IllegalArgumentException("colours are not supported on CMYK images; convert to sRGB first");
        }
        final var rgba = rgba(color);
        final var alpha = image.hasAlpha();
        final var colourBands = bands(image) - (alpha ? 1 : 0);
        final var values = new ArrayList<Double>(4);
        if (colourBands < 3) {
            values.add(0.2126 * rgba.get(0) + 0.7152 * rgba.get(1) + 0.0722 * rgba.get(2));
            values.addAll(Collections.nCopies(colourBands - 1, values.getFirst()));
        } else {
            values.addAll(rgba.subList(0, 3));
            values.addAll(Collections.nCopies(colourBands - 3, 0d));
        }
        if (alpha) {
            values.add(rgba.get(3));
        }
        if (is16Bit(image)) {
            values.replaceAll(v -> v * 257);
        }
        return values;
    }

    // ----------------------------------------------------------------------------------------------------------- alpha

    /**
     * Returns the specified image with an opaque alpha band appended (libvips' {@code addalpha} is 8.16+).
     */
    static VImage addAlpha(final VImage image) {
        return image.bandjoinConst(List.of(is16Bit(image) ? 65535d : 255d));
    }

    /**
     * Applies the specified function to the colour bands of the specified image only, then puts its alpha, if any,
     * back; CMYK images are converted to sRGB first.
     */
    static VImage colourOnly(final Arena arena, final VImage image, final UnaryOperator<VImage> function) {
        final var source = is(image, VipsInterpretation.INTERPRETATION_CMYK)
                           ? image.colourspace(VipsInterpretation.INTERPRETATION_sRGB)
                           : image;
        if (!source.hasAlpha()) {
            return function.apply(source);
        }
        final var bands = bands(source);
        final var colour = source.extractBand(0, VipsOption.Int("n", bands - 1));
        final var alpha = source.extractBand(bands - 1);
        return VImage.bandjoin(arena, List.of(function.apply(colour), alpha));
    }

    private VipsImages() {
        throw new AssertionError("instantiation is not allowed");
    }
}
