package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value FlipOperationType#NAME} operation (libvips' {@code flip}): mirrors the image.
 *
 * @param direction the direction; required.
 * @param format    the output media type; see {@link OutputParameters#format()}.
 * @param quality   the output quality; see {@link OutputParameters#quality()}.
 */
public record Flip(
        @NotNull @Nullable Direction direction,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

    /**
     * Flip directions (libvips' {@code VipsDirection}).
     */
    public enum Direction {

        /**
         * Left and right swap (a mirror image).
         */
        HORIZONTAL,

        /**
         * Top and bottom swap (upside down).
         */
        VERTICAL
    }
}
