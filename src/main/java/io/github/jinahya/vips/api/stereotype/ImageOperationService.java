package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.io.IOException;
import java.util.Optional;

/**
 * A service for operations on images.
 */
@Validated
public interface ImageOperationService {

    /**
     * Finds the operation type of the specified name.
     *
     * @param name the name of the operation type.
     * @return an optional of the operation type; empty when no type is registered under {@code name}.
     */
    Optional<ImageOperationType<?>> findType(@NotBlank String name);

    /**
     * Creates an operation on the specified image.
     * <p>
     * Whether the returned operation is complete depends on its type's {@link ImageOperationType#asynchronous()}.
     *
     * @param imageId    the identifier of the image.
     * @param type       the name of the operation type; must be registered.
     * @param parameters the parameters, an instance of the type's parameters type.
     * @return an optional of the created operation; empty when no image is identified by {@code imageId}.
     * @throws IOException if an I/O error occurs.
     */
    Optional<ImageOperation> create(@NotBlank String imageId, @NotBlank String type, @Valid @NotNull Object parameters)
            throws IOException;

    /**
     * Reads the specified operation of the specified image.
     *
     * @param imageId     the identifier of the image.
     * @param operationId the identifier of the operation.
     * @return an optional of the operation; empty when no such operation exists for the image.
     */
    Optional<ImageOperation> read(@NotBlank String imageId, @NotBlank String operationId);
}
