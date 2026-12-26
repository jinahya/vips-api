package io.github.jinahya.vips.api;

/**
 * Tells tests whether libvips is available, for {@code @EnabledIf("io.github.jinahya.vips.api.Libvips#available")}.
 * <p>
 * Where libvips is missing the tests that need it are skipped, unless the {@code vips.required} system property is
 * {@code true} (as in {@code docker compose run --rm it}), in which case they fail: a broken image must not pass with
 * every libvips test skipped.
 */
public final class Libvips {

    /**
     * The system property which, when {@code true}, makes a missing libvips an error.
     */
    public static final String PROPERTY_REQUIRED = "vips.required";

    private static final Throwable FAILURE;

    static {
        Throwable failure = null;
        try {
            Class.forName("app.photofox.vipsffm.Vips"); // initializing it loads libvips
        } catch (final Throwable t) {
            failure = t;
        }
        FAILURE = failure;
    }

    /**
     * Returns whether libvips is available.
     *
     * @return {@code true} when libvips is loaded; {@code false} when it is missing and not required.
     * @throws IllegalStateException when libvips is missing and {@value #PROPERTY_REQUIRED} is {@code true}.
     */
    public static boolean available() {
        if (FAILURE == null) {
            return true;
        }
        if (Boolean.getBoolean(PROPERTY_REQUIRED)) {
            throw new IllegalStateException("libvips is required (-D" + PROPERTY_REQUIRED + "=true) but missing",
                                            FAILURE);
        }
        return false;
    }

    private Libvips() {
        throw new AssertionError("instantiation is not allowed");
    }
}
