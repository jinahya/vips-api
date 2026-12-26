package io.github.jinahya.vips.api.stereotype.intrinsic;

import org.jspecify.annotations.Nullable;

/**
 * The output part shared by the parameters of every {@link VipsImageOperationType}: in which format, and at which
 * quality, the resulting images are encoded.
 * <p>
 * Parameter records implement this with two components, constrained as {@link Thumbnail#format()} and
 * {@link Thumbnail#quality()} are: {@code @Pattern(regexp = OutputParameters.FORMAT_PATTERN) @Nullable String format}
 * and {@code @Min(1) @Max(100) @Nullable Integer quality}.
 */
public interface OutputParameters {

    /**
     * The regular expression of the supported output formats.
     */
    String FORMAT_PATTERN = "image/(jpeg|png|webp|avif|gif)";

    /**
     * The maximum width and height, in pixels, of an image an operation enlarges (e.g. {@code thumbnail} with
     * {@code size: up}, {@code resize} with a scale above {@code 1}).
     */
    int MAX_DIMENSION = 8192;

    /**
     * Returns the output media type, one of {@code image/jpeg}, {@code image/png}, {@code image/webp},
     * {@code image/avif} and {@code image/gif}.
     *
     * @return the output media type; {@code null} for the source's format when it is one of those, {@code image/jpeg}
     * otherwise.
     */
    @Nullable
    String format();

    /**
     * Returns the output quality, {@code 1}..{@code 100}, for lossy formats.
     *
     * @return the output quality; {@code null} for the format's default. Ignored by lossless formats ({@code image/png},
     * {@code image/gif}).
     */
    @Nullable
    Integer quality();
}
