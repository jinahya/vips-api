package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value SharpenOperationType#NAME} operation (libvips' {@code sharpen}): an unsharp mask on
 * the image's lightness.
 *
 * @param sigma   the radius of the mask, {@code 0.1}..{@code 10}; {@code null} for libvips' default ({@code 0.5}),
 *                suited to screen-sized images. Larger values sharpen coarser detail.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Sharpen(
        @DecimalMin("0.1") @DecimalMax("10") @Nullable Double sigma,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
