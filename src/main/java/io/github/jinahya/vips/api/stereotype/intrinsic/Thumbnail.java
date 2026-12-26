package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value ThumbnailOperationType#NAME} operation (libvips' {@code thumbnail}).
 * <p>
 * The image is auto-rotated (EXIF orientation) and its metadata is stripped.
 *
 * @param width   the target width in pixels.
 * @param height  the target height in pixels; {@code null} to derive it from {@code width} (keeping the aspect ratio).
 * @param size    whether to only downsize, only upsize, both, or force the exact size; {@code null} for
 *                {@link Size#DOWN}.
 * @param crop    how to crop to fill the {@code width}×{@code height} box; {@code null} for {@link Crop#NONE} (fit
 *                inside the box, no cropping).
 * @param format  the output media type, one of {@code image/jpeg}, {@code image/png}, {@code image/webp},
 *                {@code image/avif}, {@code image/gif}; {@code null} for the source's format when it is one of those,
 *                {@code image/jpeg} otherwise.
 * @param quality the output quality, {@code 1}..{@code 100}; {@code null} for the format's default; ignored by lossless
 *                formats.
 */
public record Thumbnail(
        @Positive @Max(MAX_DIMENSION) int width,
        @Positive @Max(MAX_DIMENSION) @Nullable Integer height,
        @Nullable Size size,
        @Nullable Crop crop,
        @Pattern(regexp = "image/(jpeg|png|webp|avif|gif)") @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality) {

    /**
     * The maximum width and height, in pixels.
     */
    public static final int MAX_DIMENSION = 8192;

    /**
     * Whether to downsize, upsize, or both (libvips' {@code VipsSize}).
     */
    public enum Size {

        /**
         * Only upsize.
         */
        UP,

        /**
         * Only downsize; a smaller image is left as it is.
         */
        DOWN,

        /**
         * Both upsize and downsize.
         */
        BOTH,

        /**
         * Force the exact size, breaking the aspect ratio.
         */
        FORCE
    }

    /**
     * How to crop to fill the target box (libvips' {@code VipsInteresting}).
     */
    public enum Crop {

        /**
         * Don't crop; fit inside the box.
         */
        NONE,

        /**
         * Crop from the centre.
         */
        CENTRE,

        /**
         * Crop to the region of highest entropy.
         */
        ENTROPY,

        /**
         * Crop to the region most likely to draw attention (smart crop).
         */
        ATTENTION,

        /**
         * Crop from the low coordinate (top or left).
         */
        LOW,

        /**
         * Crop from the high coordinate (bottom or right).
         */
        HIGH,

        /**
         * Keep everything; the result may be larger than the box.
         */
        ALL
    }
}
