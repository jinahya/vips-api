package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.io.IOException;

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
     * Creates an image from the specified source.
     *
     * @param source the source of the image; its content is read, but not closed, by this method.
     * @return the identifier of the created image.
     * @throws IOException if an I/O error occurs.
     */
    @NotBlank
    String create(@Valid @NotNull ImageSource source) throws IOException;
}
