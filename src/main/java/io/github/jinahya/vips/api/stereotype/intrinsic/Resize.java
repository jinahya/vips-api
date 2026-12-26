package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value ResizeOperationType#NAME} operation (libvips' {@code resize}): scales the image by a
 * factor. For a target size in pixels, use {@code thumbnail}.
 *
 * @param scale   the horizontal (and, without {@code vscale}, vertical) scale factor, e.g. {@code 0.5} for half;
 *                above {@code 0}, at most {@code 8}. An enlarged image may not exceed
 *                {@value OutputParameters#MAX_DIMENSION} pixels on either side.
 * @param vscale  the vertical scale factor; {@code null} for {@code scale}.
 * @param kernel  the resampling kernel; {@code null} for {@link Kernel#LANCZOS3}.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Resize(
        @Positive @DecimalMax("8") double scale,
        @Positive @DecimalMax("8") @Nullable Double vscale,
        @Nullable Kernel kernel,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

    /**
     * Resampling kernels (libvips' {@code VipsKernel}).
     */
    public enum Kernel {

        /**
         * Nearest neighbour: blocky, keeps hard pixel edges (e.g. pixel art).
         */
        NEAREST,

        /**
         * Bilinear.
         */
        LINEAR,

        /**
         * Bicubic (Catmull-Rom).
         */
        CUBIC,

        /**
         * Mitchell-Netravali.
         */
        MITCHELL,

        /**
         * Lanczos, two lobes.
         */
        LANCZOS2,

        /**
         * Lanczos, three lobes: sharp, the default.
         */
        LANCZOS3
    }
}
