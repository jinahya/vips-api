package io.github.jinahya.vips.api.stereotype.intrinsic;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of the {@value IccOperationType#NAME} operation (libvips' {@code icc_transform}): converts the image
 * from its embedded ICC profile (or, without one, sRGB, or CMYK for CMYK images) to one of libvips' built-in
 * profiles, and attaches that profile to the output.
 * <p>
 * Only built-in profiles can be named: clients can't supply profile files or paths.
 *
 * @param profile the target profile; required.
 * @param intent  the rendering intent; {@code null} for {@link Intent#RELATIVE}.
 * @param format  the output media type; see {@link OutputParameters#format()}.
 * @param quality the output quality; see {@link OutputParameters#quality()}.
 */
public record Icc(
        @NotNull @Nullable Profile profile,
        @Nullable Intent intent,
        @Pattern(regexp = FORMAT_PATTERN) @Nullable String format,
        @Min(1) @Max(100) @Nullable Integer quality)
        implements OutputParameters {

    /**
     * libvips' built-in ICC profiles.
     */
    public enum Profile {

        /**
         * sRGB.
         */
        SRGB("srgb"),

        /**
         * Display P3.
         */
        P3("p3"),

        /**
         * libvips' default CMYK profile.
         */
        CMYK("cmyk");

        Profile(final String name) {
            this.builtin = name;
        }

        final String builtin;
    }

    /**
     * Rendering intents (libvips' {@code VipsIntent}).
     */
    public enum Intent {

        /**
         * Perceptual: compresses the whole gamut, keeping relations between colours.
         */
        PERCEPTUAL,

        /**
         * Relative colorimetric: keeps in-gamut colours, clips the rest.
         */
        RELATIVE,

        /**
         * Saturation: keeps saturation over accuracy (e.g. charts).
         */
        SATURATION,

        /**
         * Absolute colorimetric: like {@link #RELATIVE}, without adapting the white point.
         */
        ABSOLUTE
    }
}
