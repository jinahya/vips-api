package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value SplitOperationType#NAME} operation: cuts a tall image (e.g. a product-detail page) into
 * full-width pieces, top to bottom, each at most {@code maxHeight} high; the last one holds the remainder. An image no
 * taller than {@code maxHeight} gives one piece. At most {@value VipsImageOperationType#MAX_OUTPUTS} pieces are
 * allowed, or the operation fails.
 *
 * @param maxHeight the maximum height of a piece, in pixels.
 * @param format    the output media type; see {@link OutputParameters#format()}.
 * @param quality   the output quality; see {@link OutputParameters#quality()}.
 */
public record Split(
        @Positive int maxHeight,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
