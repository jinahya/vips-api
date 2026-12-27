package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value PadOperationType#NAME} operation (libvips' {@code embed}): adds margins around the
 * image. The result may not exceed {@value OutputParameters#MAX_DIMENSION} pixels on either side.
 *
 * @param top        the top margin in pixels; {@code null} for {@code 0}.
 * @param right      the right margin in pixels; {@code null} for {@code 0}.
 * @param bottom     the bottom margin in pixels; {@code null} for {@code 0}.
 * @param left       the left margin in pixels; {@code null} for {@code 0}.
 * @param extend     how the margins are filled; {@code null} for {@link Extend#BACKGROUND}.
 * @param background the colour of the margins with {@link Extend#BACKGROUND}, {@code #RRGGBB} or {@code #RRGGBBAA};
 *                   {@code null} for black (transparent for images with an alpha channel).
 * @param format     the output media type; see {@link OutputParameters#format()}.
 * @param quality    the output quality; see {@link OutputParameters#quality()}.
 */
public record Pad(
        @PositiveOrZero @Max(MAX_DIMENSION) @Nullable Integer top,
        @PositiveOrZero @Max(MAX_DIMENSION) @Nullable Integer right,
        @PositiveOrZero @Max(MAX_DIMENSION) @Nullable Integer bottom,
        @PositiveOrZero @Max(MAX_DIMENSION) @Nullable Integer left,
        @Nullable Extend extend,
        @Pattern(regexp = COLOR_PATTERN) @Nullable String background,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
