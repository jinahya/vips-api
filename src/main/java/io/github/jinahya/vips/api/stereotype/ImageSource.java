package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;

import java.io.InputStream;

/**
 * A source of an image to create.
 * <p>
 * The {@link #content() content} is streamed, never aggregated, and can be read only once (it is typically a request
 * body). The creator of an instance owns the stream and closes it; consumers read it but don't close it.
 *
 * @param type    the media type of the image.
 * @param length  the length of the image in bytes; {@code null} when unknown (e.g. chunked transfer).
 * @param content the content of the image.
 */
public record ImageSource(
        @NotNull MediaType type,
        @Nullable @PositiveOrZero Long length,
        @NotNull InputStream content) {
}
