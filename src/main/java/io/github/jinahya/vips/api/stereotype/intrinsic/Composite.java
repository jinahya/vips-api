package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value CompositeOperationType#NAME} operation (libvips' {@code composite2}): draws another
 * stored image (e.g. a watermark) over the image. The result has the size of the image; parts of the overlay outside
 * it are cut. The overlay must exist when the operation runs, or the operation fails.
 *
 * @param overlay the identifier of the image to draw over this one; required.
 * @param gravity where the overlay goes; {@code null} for {@link Gravity#NORTH_WEST} (the top-left corner).
 * @param x       a horizontal offset, in pixels, added to the gravity's position (negative moves left);
 *                {@code null} for {@code 0}.
 * @param y       a vertical offset, in pixels, added to the gravity's position (negative moves up); {@code null} for
 *                {@code 0}.
 * @param opacity the opacity of the overlay, {@code 0} (invisible) to {@code 1}; {@code null} for {@code 1}.
 * @param mode    how the overlay is blended; {@code null} for {@link Mode#OVER}.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Composite(
        @NotBlank @Nullable String overlay,
        @Nullable Gravity gravity,
        @Min(-MAX_DIMENSION) @Max(MAX_DIMENSION) @Nullable Integer x,
        @Min(-MAX_DIMENSION) @Max(MAX_DIMENSION) @Nullable Integer y,
        @PositiveOrZero @DecimalMax("1") @Nullable Double opacity,
        @Nullable Mode mode,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

    /**
     * Blend modes (a subset of libvips' {@code VipsBlendMode}; see the PDF blend modes).
     */
    public enum Mode {

        /**
         * The overlay over the image, as two semi-transparent slides.
         */
        OVER,

        /**
         * Multiplies the colours: never lighter.
         */
        MULTIPLY,

        /**
         * Inverse of multiplying the inverses: never darker.
         */
        SCREEN,

        /**
         * Multiplies or screens, depending on the image.
         */
        OVERLAY,

        /**
         * The darker of the two.
         */
        DARKEN,

        /**
         * The lighter of the two.
         */
        LIGHTEN,

        /**
         * Brightens the image to reflect the overlay.
         */
        COLOUR_DODGE,

        /**
         * Darkens the image to reflect the overlay.
         */
        COLOUR_BURN,

        /**
         * Multiplies or screens, depending on the overlay.
         */
        HARD_LIGHT,

        /**
         * Darkens or lightens, depending on the overlay.
         */
        SOFT_LIGHT,

        /**
         * The difference of the two.
         */
        DIFFERENCE,

        /**
         * Like {@link #DIFFERENCE}, with lower contrast.
         */
        EXCLUSION
    }
}
