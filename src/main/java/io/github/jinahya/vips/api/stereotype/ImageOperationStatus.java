package io.github.jinahya.vips.api.stereotype;

/**
 * The status of an {@link ImageOperation}.
 */
public enum ImageOperationStatus {

    /**
     * Accepted, not started yet.
     */
    PENDING,

    /**
     * Being processed.
     */
    RUNNING,

    /**
     * Completed; the operation's results are available.
     */
    SUCCEEDED,

    /**
     * Completed with an error.
     */
    FAILED;

    /**
     * Tells whether this status is final.
     *
     * @return {@code true} for {@link #SUCCEEDED} and {@link #FAILED}; {@code false} otherwise.
     */
    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED;
    }
}
