package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;
import org.springframework.validation.annotation.Validated;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;

/**
 * A service for images.
 * <p>
 * Methods of this interface are blocking, and each call is one unit of work on the calling thread, which matches
 * vips-ffm's confined arenas ({@code Vips.run(arena -> ...)} on one thread).
 * <p>
 * Constraints declared here are enforced when the host application has a Bean Validation provider (and, outside Spring
 * Boot, a {@code MethodValidationPostProcessor}).
 */
@Validated
public interface ImageService {

    /**
     * Creates an image from the specified content.
     *
     * @param content the content of the image; its stream is read, but not closed, by this method.
     * @return the identifier of the created image.
     * @throws IOException if an I/O error occurs.
     */
    String create(@Valid @NotNull ImageContent content) throws IOException;

    /**
     * Creates one image. Invoke the writer once on the calling thread, own and close its stream, and publish
     * only after both writing and finalization succeed. Discard partial writes on failure. Never retain the writer.
     * Override to stream directly into staged storage. The default bridges to the input API via a temporary file.
     *
     * @param type the encoded media type
     * @param filename the optional display name
     * @param writer the synchronous encoder
     * @return the created image identifier
     * @throws IOException if encoding or storage fails
     */
    default String create(@NotBlank String type, @Nullable String filename, @NotNull ImageWriter writer)
            throws IOException {
        final var file = Files.createTempFile("vips-api-", ".img");
        Throwable failure = null;
        try {
            try (var output = new BufferedOutputStream(Files.newOutputStream(file))) {
                writer.writeTo(output);
            }
            try (var input = Files.newInputStream(file)) {
                return create(new ImageContent(type, Files.size(file), filename, input));
            }
        } catch (final Throwable t) {
            failure = t;
            throw t;
        } finally {
            try {
                Files.deleteIfExists(file);
            } catch (final IOException e) {
                if (failure != null) {
                    failure.addSuppressed(e);
                } else {
                    System.getLogger(ImageService.class.getName()).log(
                            System.Logger.Level.WARNING, "Could not remove staged image " + file, e);
                }
            }
        }
    }

    /**
     * Tells whether an image is identified by the specified identifier.
     *
     * @param id the identifier of the image.
     * @return {@code true} when an image is identified by {@code id}; {@code false} otherwise.
     * @throws IOException if an I/O error occurs.
     */
    boolean exists(@NotBlank String id) throws IOException;

    /**
     * Reads the image identified by the specified identifier.
     * <p>
     * The type of the returned content is the detected (stored) type, never {@code null}. The stream of the returned
     * content is open: the caller must close it. It must not depend on anything confined to this call (e.g. a vips-ffm
     * arena).
     *
     * @param id the identifier of the image.
     * @return an optional of the content of the image; empty when no image is identified by {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    Optional<ImageContent> read(@NotBlank String id) throws IOException;

    /**
     * Replaces the content of the image identified by the specified identifier.
     *
     * @param id      the identifier of the image.
     * @param content the new content of the image; its stream is read, but not closed, by this method.
     * @return {@code true} when the image was updated; {@code false} when no image is identified by {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    boolean update(@NotBlank String id, @Valid @NotNull ImageContent content) throws IOException;

    /**
     * Deletes the image identified by the specified identifier.
     *
     * @param id the identifier of the image.
     * @return {@code true} when the image was deleted; {@code false} when no image is identified by {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    boolean delete(@NotBlank String id) throws IOException;
}
