package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value AdjustOperationType#NAME} operation: changes the tones and colours of the image, in
 * this order: saturation and hue (in LCh), then contrast and brightness, then gamma. The alpha channel, if any, is
 * left as it is; CMYK images become sRGB.
 * <p>
 * Every parameter is a factor whose neutral value leaves the image as it is.
 *
 * @param brightness multiplies the values, e.g. {@code 1.2} for 20% brighter; {@code 0}..{@code 10}, {@code null}
 *                   for {@code 1}.
 * @param contrast   scales the values away from (above 1) or towards (below 1) the middle grey; {@code 0}..{@code 10},
 *                   {@code null} for {@code 1}.
 * @param saturation multiplies the chroma, {@code 0} for grey; {@code 0}..{@code 10}, {@code null} for {@code 1}.
 * @param hue        rotates the hue, in degrees; {@code -360}..{@code 360}, {@code null} for {@code 0}.
 * @param gamma      brightens (above 1) or darkens (below 1) the mid-tones, keeping black and white; above
 *                   {@code 0}, at most {@code 10}, {@code null} for {@code 1}.
 * @param format     the output media type; see {@link OutputParameters#format()}.
 * @param quality    the output quality; see {@link OutputParameters#quality()}.
 */
public record Adjust(
        @PositiveOrZero @DecimalMax("10") @Nullable Double brightness,
        @PositiveOrZero @DecimalMax("10") @Nullable Double contrast,
        @PositiveOrZero @DecimalMax("10") @Nullable Double saturation,
        @DecimalMin("-360") @DecimalMax("360") @Nullable Double hue,
        @Positive @DecimalMax("10") @Nullable Double gamma,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
