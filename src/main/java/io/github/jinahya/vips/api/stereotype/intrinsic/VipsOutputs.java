package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;

/**
 * Output formats and encoding, shared by the {@link VipsImageOperationType}s.
 */
final class VipsOutputs {

    static final String DEFAULT_FORMAT = "image/jpeg";

    /**
     * Supported output formats: media type to libvips' save suffix (also the file extension).
     */
    private static final Map<String, String> SUFFIXES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/avif", ".avif",
            "image/gif", ".gif"
    );

    private static final Set<String> LOSSLESS = Set.of("image/png", "image/gif");

    /**
     * Returns the output format: the requested one, else the source's when supported, else {@value #DEFAULT_FORMAT}.
     */
    static String format(final @Nullable String requested, final @Nullable String source) {
        if (requested != null) {
            return requested;
        }
        return source != null && SUFFIXES.containsKey(source) ? source : DEFAULT_FORMAT;
    }

    /**
     * Returns libvips' save suffix (also the file extension) of the specified supported format.
     */
    static String suffix(final String format) {
        final var suffix = SUFFIXES.get(format);
        if (suffix == null) {
            throw new IllegalArgumentException("unsupported output format: " + format);
        }
        return suffix;
    }

    /**
     * Returns the file name of an output: the source's base name, numbered when there are several outputs, with the
     * output's suffix; {@code null} when the source has no name.
     *
     * @param source the source's file name; may be {@code null}.
     * @param suffix the output's suffix, e.g. {@code .png}.
     * @param index  the index of the output.
     * @param count  the number of outputs.
     */
    static @Nullable String filename(final @Nullable String source, final String suffix, final int index,
                                     final int count) {
        if (source == null) {
            return null;
        }
        final var dot = source.lastIndexOf('.');
        final var base = dot > 0 ? source.substring(0, dot) : source;
        return (count > 1 ? base + '-' + (index + 1) : base) + suffix;
    }

    /**
     * Encodes the specified image, without metadata (e.g. GPS), in the specified format; call inside the
     * {@code Vips.run} the image belongs to.
     */
    static byte[] encode(final VImage image, final String format, final @Nullable Integer quality) {
        final var options = new ArrayList<VipsOption>();
        options.add(VipsOption.Boolean("strip", true));
        if (quality != null && !LOSSLESS.contains(format)) {
            options.add(VipsOption.Int("Q", quality));
        }
        final var output = new ByteArrayOutputStream();
        image.writeToStream(output, suffix(format), options.toArray(VipsOption[]::new));
        return output.toByteArray();
    }

    private VipsOutputs() {
        throw new AssertionError("instantiation is not allowed");
    }
}
