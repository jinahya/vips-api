package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value FlattenOperationType#NAME} operation (libvips' {@code flatten}): removes the alpha
 * channel, blending translucent pixels with a background colour. Images without alpha are left as they are.
 *
 * @param background the background colour, {@code #RRGGBB} (an alpha, if given, is ignored); {@code null} for white.
 * @param format     the output media type; see {@link OutputParameters#format()}.
 * @param quality    the output quality; see {@link OutputParameters#quality()}.
 */
public record Flatten(
        @Pattern(regexp = COLOR_PATTERN) @Nullable String background,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
