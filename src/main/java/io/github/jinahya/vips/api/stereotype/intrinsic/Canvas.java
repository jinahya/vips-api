package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value CanvasOperationType#NAME} operation (libvips' {@code gravity}): places the image on a
 * canvas of the specified size. Where the canvas is smaller than the image, the image is cut.
 *
 * @param width      the width of the canvas in pixels.
 * @param height     the height of the canvas in pixels.
 * @param gravity    where the image goes on the canvas; {@code null} for {@link Gravity#CENTRE}.
 * @param extend     how the rest of the canvas is filled; {@code null} for {@link Extend#BACKGROUND}.
 * @param background the colour of the canvas with {@link Extend#BACKGROUND}, {@code #RRGGBB} or {@code #RRGGBBAA};
 *                   {@code null} for black (transparent for images with an alpha channel).
 * @param format     the output media type; see {@link OutputParameters#format()}.
 * @param quality    the output quality; see {@link OutputParameters#quality()}.
 */
public record Canvas(
        @Positive @Max(MAX_DIMENSION) int width,
        @Positive @Max(MAX_DIMENSION) int height,
        @Nullable Gravity gravity,
        @Nullable Extend extend,
        @Pattern(regexp = COLOR_PATTERN) @Nullable String background,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
