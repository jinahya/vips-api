package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value ConvertOperationType#NAME} operation: re-encodes the image in another format, at the
 * same size (rotated upright, metadata stripped).
 *
 * @param format  the output media type; required.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Convert(
        @NotNull @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
