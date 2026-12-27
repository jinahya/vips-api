package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value ColourspaceOperationType#NAME} operation (libvips' {@code colourspace}): converts
 * the image to another colour space. To convert between ICC profiles (e.g. to Display P3), use {@code icc}.
 * <p>
 * The output format must hold the result, or the saver converts it back: CMYK is kept by {@code image/jpeg} and
 * {@code image/tiff}; 16 bits by {@code image/png} and {@code image/tiff}.
 *
 * @param space   the colour space; required.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Colourspace(
        @NotNull @Nullable Space space,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

    /**
     * Colour spaces (a subset of libvips' {@code VipsInterpretation}).
     */
    public enum Space {

        /**
         * sRGB, 8 bits a band.
         */
        SRGB,

        /**
         * Greyscale, 8 bits.
         */
        B_W,

        /**
         * CMYK, with libvips' built-in CMYK profile attached.
         */
        CMYK,

        /**
         * sRGB, 16 bits a band.
         */
        RGB16,

        /**
         * Greyscale, 16 bits.
         */
        GREY16
    }
}
