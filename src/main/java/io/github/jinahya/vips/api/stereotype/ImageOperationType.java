package io.github.jinahya.vips.api.stereotype;

import java.util.List;

/**
 * A type of operation on images, e.g. {@code thumbnail}: the extension point of this module.
 * <p>
 * Every Spring bean implementing this interface is registered by its {@link #name() name}; names must be unique. The
 * module provides built-in types (e.g. {@code thumbnail}); host applications add their own (e.g. splitting a tall
 * product-detail image into pages) the same way.
 *
 * @param <P> the type of the parameters; a record with Bean Validation constraints, bound from the request's JSON.
 */
public interface ImageOperationType<P> {

    /**
     * Returns the name of this type, as used in requests, e.g. {@code thumbnail}.
     *
     * @return the name of this type.
     */
    String name();

    /**
     * Returns the type of the parameters of this operation type.
     *
     * @return the type of the parameters.
     */
    Class<P> parametersType();

    /**
     * Tells whether operations of this type run asynchronously: when {@code true}, an operation is created
     * {@link ImageOperationStatus#PENDING PENDING} and applied in the background; when {@code false} (the default), it
     * is applied while being created, on the calling thread.
     *
     * @return {@code true} to apply operations of this type asynchronously; {@code false} otherwise.
     */
    default boolean asynchronous() {
        return false;
    }

    /**
     * Applies an operation of this type to the specified image, storing the resulting images.
     * <p>
     * Each invocation is one unit of work on one thread, so vips-ffm's confined arenas fit: do the vips work in
     * {@code Vips.run(arena -> ...)} and let nothing native escape it, only plain values such as encoded bytes. Types
     * backed by libvips can extend {@code stereotype.intrinsic.VipsImageOperationType}, which does this.
     *
     * @param imageId    the identifier of the image.
     * @param parameters the parameters, already validated.
     * @return the identifiers of the created images, in order.
     * @throws Exception if the operation fails.
     */
    List<String> apply(String imageId, P parameters) throws Exception;
}
