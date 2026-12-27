package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value InvertOperationType#NAME} operation (libvips' {@code invert}): makes a negative of the
 * image. The alpha channel, if any, is left as it is; CMYK images become sRGB first.
 *
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Invert(
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
