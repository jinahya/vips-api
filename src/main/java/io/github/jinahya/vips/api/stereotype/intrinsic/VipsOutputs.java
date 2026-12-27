package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VCustomTarget;
import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.ValueLayout;
import java.util.concurrent.atomic.AtomicReference;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;

/**
 * Output formats and encoding, shared by the {@link VipsImageOperationType}s.
 */
final class VipsOutputs {

    static final String DEFAULT_FORMAT = "image/jpeg";

    private static final String TIFF = "image/tiff";

    /**
     * Supported output formats: media type to libvips' save suffix (also the file extension).
     */
    private static final Map<String, String> SUFFIXES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/avif", ".avif",
            "image/heif", ".heic",
            "image/gif", ".gif",
            TIFF, ".tif"
    );

    private static final Set<String> LOSSLESS = Set.of("image/png", "image/gif", TIFF);

    /**
     * libvips' {@code VIPS_FOREIGN_KEEP_ICC}: of all the metadata, savers keep only the ICC profile (libvips 8.15+).
     */
    private static final int KEEP_ICC = 1 << 3;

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
     * Encodes the specified image in the specified format, keeping only its ICC profile (so colours stay right) and no
     * other metadata (e.g. EXIF with GPS); call inside the {@code Vips.run} the image belongs to.
     */
    static void encode(final Arena arena, final VImage image, final String format, final @Nullable Integer quality,
                       final OutputStream output) throws IOException {
        final var options = new ArrayList<VipsOption>();
        options.add(VipsOption.Enum("keep", KEEP_ICC)); // a flags argument; libvips takes it as an int
        if (quality != null && !LOSSLESS.contains(format)) {
            options.add(VipsOption.Int("Q", quality));
        }
        if (TIFF.equals(format)) {
            // libtiff seeks while writing, which a stream target can't do
            output.write(image.tiffsaveBuffer(options.toArray(VipsOption[]::new)).getBytes());
            return;
        }
        // writeToStream closes its stream. Keep ownership in storage and never throw through an FFM upcall.
        final var failure = new AtomicReference<Throwable>();
        final var target = new VCustomTarget(arena, data -> {
            if (failure.get() != null) {
                return -1;
            }
            try {
                output.write(data.toArray(ValueLayout.JAVA_BYTE));
                return data.byteSize();
            } catch (final Throwable t) {
                failure.compareAndSet(null, t);
                return -1;
            }
        }, () -> failure.get() == null ? 0 : -1);
        try {
            image.writeToTarget(target, suffix(format), options.toArray(VipsOption[]::new));
        } finally {
            switch (failure.get()) {
                case null -> { }
                case IOException e -> throw e;
                case RuntimeException e -> throw e;
                case Error e -> throw e;
                default -> throw new IOException(failure.get());
            }
        }
    }

    private VipsOutputs() {
        throw new AssertionError("instantiation is not allowed");
    }
}
