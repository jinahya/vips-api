package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value TrimOperationType#NAME} operation (libvips' {@code find_trim}, then
 * {@code extract_area}): cuts away the borders of the background colour. An image that is all background is left as
 * it is.
 *
 * @param threshold  how far, {@code 0}..{@code 255}, a pixel may differ from the background and still count as
 *                   background; {@code null} for {@code 10}.
 * @param background the background colour, {@code #RRGGBB}; {@code null} for the colour of the top-left pixel.
 * @param format     the output media type; see {@link OutputParameters#format()}.
 * @param quality    the output quality; see {@link OutputParameters#quality()}.
 */
public record Trim(
        @PositiveOrZero @DecimalMax("255") @Nullable Double threshold,
        @Pattern(regexp = COLOR_PATTERN) @Nullable String background,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
