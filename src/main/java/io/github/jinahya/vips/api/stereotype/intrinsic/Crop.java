package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value CropOperationType#NAME} operation (libvips' {@code extract_area}): cuts out a
 * rectangle, in pixels of the upright image. The rectangle must lie inside the image, or the operation fails.
 *
 * @param left    the left edge.
 * @param top     the top edge.
 * @param width   the width.
 * @param height  the height.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Crop(
        @PositiveOrZero int left,
        @PositiveOrZero int top,
        @Positive int width,
        @Positive int height,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

}
