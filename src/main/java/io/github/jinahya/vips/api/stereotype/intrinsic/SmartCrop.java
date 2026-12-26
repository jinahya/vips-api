package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value SmartCropOperationType#NAME} operation (libvips' {@code smartcrop}): cuts out a
 * rectangle of the given size where the interesting part of the image is, without resizing. To resize and crop, use
 * {@code thumbnail} with {@code crop}. The size must fit inside the image, or the operation fails.
 *
 * @param width   the width.
 * @param height  the height.
 * @param focus   how to find the interesting part; {@code null} for {@link Focus#ATTENTION}.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record SmartCrop(
        @Positive int width,
        @Positive int height,
        @Nullable Focus focus,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

    /**
     * How to find the interesting part (libvips' {@code VipsInteresting}).
     */
    public enum Focus {

        /**
         * The centre.
         */
        CENTRE,

        /**
         * The region of highest entropy.
         */
        ENTROPY,

        /**
         * The region most likely to draw attention (skin tones, saturation, edges): the default.
         */
        ATTENTION,

        /**
         * The low coordinate (top or left).
         */
        LOW,

        /**
         * The high coordinate (bottom or right).
         */
        HIGH
    }
}
