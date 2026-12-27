package io.github.jinahya.vips.api.stereotype;

import java.io.IOException;
import java.io.OutputStream;

/** Writes one complete image synchronously without closing the storage service's stream. */
@FunctionalInterface
public interface ImageWriter {

    void writeTo(OutputStream output) throws IOException;
}
