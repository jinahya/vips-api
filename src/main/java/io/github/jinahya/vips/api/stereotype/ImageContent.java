package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;

/**
 * The content of an image: its media type, its length, its file name, and a stream of its bytes.
 * <p>
 * The {@link #content() content} is streamed, never aggregated, and can be read only once. Who closes it depends on the
 * direction, and each method that takes or returns an instance says so:
 * <ul>
 *   <li>passed <em>in</em> (e.g. {@link ImageService#create(ImageContent)}): the caller owns and closes the stream; the
 *   callee reads it but doesn't close it.</li>
 *   <li>returned (e.g. {@link ImageService#read(String)}): the callee opened the stream; the caller must close it.</li>
 * </ul>
 * <p>
 * The {@link #type() type} also depends on the direction:
 * <ul>
 *   <li>passed <em>in</em>: a <em>hint</em> declared by the client, which may be wrong; {@code null} when unknown
 *   (e.g. {@code application/octet-stream} or no type at all). The callee must detect the actual type from the bytes,
 *   and use the hint at most as a tie-breaker.</li>
 *   <li>returned: the type detected and stored when the image was created or updated; never {@code null}.</li>
 * </ul>
 *
 * @param type     the media type of the image, as {@code type/subtype} without parameters (e.g. {@code image/png});
 *                 see above for when it may be {@code null}. A plain string, so this layer doesn't depend on HTTP
 *                 types.
 * @param length   the length of the image in bytes, positive (no image is empty); {@code null} when unknown (e.g.
 *                 chunked transfer).
 * @param filename the file name of the image, e.g. {@code IMG_0042.HEIC}; {@code null} when unknown. Passed in, it is
 *                 client-supplied and untrusted, reduced to a base name (no directories) by the caller: a display
 *                 name and a type hint at most, never part of a storage path. Returned, it is the stored name.
 * @param content  the bytes of the image.
 */
public record ImageContent(
        @Nullable String type,
        @Positive @Nullable Long length,
        @Nullable String filename,
        @NotNull InputStream content) {

}
