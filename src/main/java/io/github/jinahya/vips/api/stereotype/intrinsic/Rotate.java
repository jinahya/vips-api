package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value RotateOperationType#NAME} operation: rotates the image clockwise.
 * <p>
 * Multiples of 90 degrees are exact (libvips' {@code rot}); other angles (libvips' {@code rotate}) enlarge the canvas
 * to fit, filling the corners with the background colour.
 *
 * @param angle      the angle in degrees, clockwise, {@code -360}..{@code 360}.
 * @param background the colour of the corners for angles other than multiples of 90, {@code #RRGGBB} or
 *                   {@code #RRGGBBAA}; {@code null} for black (transparent for images with an alpha channel).
 * @param format     the output media type; see {@link OutputParameters#format()}.
 * @param quality    the output quality; see {@link OutputParameters#quality()}.
 */
public record Rotate(
        @DecimalMin("-360") @DecimalMax("360") double angle,
        @Pattern(regexp = COLOR_PATTERN) @Nullable String background,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
