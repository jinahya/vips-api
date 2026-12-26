package io.github.jinahya.vips.api.stereotype;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * An operation applied to an image: a resource that exists from the moment it is created, whatever its status.
 * <p>
 * An {@link ImageOperationType} decides whether an operation completes while it is created (synchronous) or later
 * (asynchronous); clients read the {@link #status() status} either way.
 *
 * @param id          the identifier of this operation.
 * @param imageId     the identifier of the image this operation applies to.
 * @param type        the {@link ImageOperationType#name() name} of the operation type, e.g. {@code thumbnail}.
 * @param parameters  the parameters, an instance of the type's
 *                    {@link ImageOperationType#parametersType() parameters type}.
 * @param status      the status.
 * @param results     the identifiers of the images this operation created, in order; empty unless
 *                    {@link ImageOperationStatus#SUCCEEDED SUCCEEDED}.
 * @param error       a description of the error; {@code null} unless {@link ImageOperationStatus#FAILED FAILED}.
 * @param createdAt   when this operation was created.
 * @param completedAt when this operation completed; {@code null} until its status is terminal.
 */
public record ImageOperation(
        @NotBlank String id,
        @NotBlank String imageId,
        @NotBlank String type,
        @NotNull Object parameters,
        @NotNull ImageOperationStatus status,
        @NotNull List<String> results,
        @Nullable String error,
        @NotNull Instant createdAt,
        @Nullable Instant completedAt) {

    /**
     * Creates a new {@link ImageOperationStatus#PENDING PENDING} operation.
     *
     * @param id         the identifier of the operation.
     * @param imageId    the identifier of the image.
     * @param type       the name of the operation type.
     * @param parameters the parameters.
     * @param createdAt  when the operation is created.
     * @return a new pending operation.
     */
    public static ImageOperation pending(final String id, final String imageId, final String type,
                                         final Object parameters, final Instant createdAt) {
        return new ImageOperation(id, imageId, type, parameters, ImageOperationStatus.PENDING, List.of(), null,
                                  createdAt, null);
    }

    /**
     * Creates a new instance.
     */
    public ImageOperation {
        results = List.copyOf(results);
    }

    /**
     * Returns a copy of this operation, {@link ImageOperationStatus#RUNNING RUNNING}.
     *
     * @return a running copy of this operation.
     */
    public ImageOperation running() {
        return new ImageOperation(id, imageId, type, parameters, ImageOperationStatus.RUNNING, List.of(), null,
                                  createdAt, null);
    }

    /**
     * Returns a copy of this operation, {@link ImageOperationStatus#SUCCEEDED SUCCEEDED} with the specified results.
     *
     * @param results     the identifiers of the created images, in order.
     * @param completedAt when the operation completed.
     * @return a succeeded copy of this operation.
     */
    public ImageOperation succeeded(final List<String> results, final Instant completedAt) {
        return new ImageOperation(id, imageId, type, parameters, ImageOperationStatus.SUCCEEDED, results, null,
                                  createdAt, completedAt);
    }

    /**
     * Returns a copy of this operation, {@link ImageOperationStatus#FAILED FAILED} with the specified error.
     *
     * @param error       a description of the error.
     * @param completedAt when the operation completed.
     * @return a failed copy of this operation.
     */
    public ImageOperation failed(final String error, final Instant completedAt) {
        return new ImageOperation(id, imageId, type, parameters, ImageOperationStatus.FAILED, List.of(), error,
                                  createdAt, completedAt);
    }
}
