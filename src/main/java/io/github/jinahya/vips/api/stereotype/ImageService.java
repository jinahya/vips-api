package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.io.IOException;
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
     * Reads the image identified by the specified identifier.
     * <p>
     * The stream of the returned content is open: the caller must close it. It must not depend on anything confined to
     * this call (e.g. a vips-ffm arena).
     *
     * @param id the identifier of the image.
     * @return an optional of the content of the image; empty when no image is identified by {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    Optional<ImageContent> read(@NotBlank String id) throws IOException;
}
