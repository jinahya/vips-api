package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;

import java.io.InputStream;

/**
 * The content of an image: its media type, its length, and a stream of its bytes.
 * <p>
 * The {@link #content() content} is streamed, never aggregated, and can be read only once. Who closes it depends on the
 * direction, and each method that takes or returns an instance says so:
 * <ul>
 *   <li>passed <em>in</em> (e.g. {@link ImageService#create(ImageContent)}): the caller owns and closes the stream; the
 *   callee reads it but doesn't close it.</li>
 *   <li>returned (e.g. {@link ImageService#read(String)}): the callee opened the stream; the caller must close it.</li>
 * </ul>
 *
 * @param type    the media type of the image.
 * @param length  the length of the image in bytes; {@code null} when unknown (e.g. chunked transfer).
 * @param content the bytes of the image.
 */
public record ImageContent(
        @NotNull MediaType type,
        @Nullable @PositiveOrZero Long length,
        @NotNull InputStream content) {
}
