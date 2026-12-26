package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value BlurOperationType#NAME} operation (libvips' {@code gaussblur}): a Gaussian blur.
 *
 * @param sigma   the standard deviation of the Gaussian, in pixels, above {@code 0}, at most {@code 100}; larger is
 *                blurrier (e.g. {@code 2} softens, {@code 20} obscures).
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Blur(
        @Positive @DecimalMax("100") double sigma,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
