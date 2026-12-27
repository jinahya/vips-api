package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsBlendMode;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code composite2}, with a second stored image.
 */
@Component
class CompositeOperationType
        extends VipsImageOperationType<Composite> {

    static final String NAME = "composite";

    CompositeOperationType(final ImageService imageService) {
        super(NAME, Composite.class, imageService);
    }

    @Override
    protected List<String> inputs(final Composite parameters) {
        return List.of(Objects.requireNonNull(parameters.overlay(), "overlay"));
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Composite parameters) {
        throw new IllegalStateException("the overlay was not loaded"); // never: inputs(...) names it
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final List<VImage> inputs,
                                   final Composite parameters) {
        var overlay = inputs.getFirst();
        final double opacity = Objects.requireNonNullElse(parameters.opacity(), 1d);
        if (opacity < 1) {
            if (!overlay.hasAlpha()) {
                overlay = VipsImages.addAlpha(overlay);
            }
            final var bands = VipsImages.bands(overlay);
            final var a = new ArrayList<>(Collections.nCopies(bands - 1, 1d));
            a.add(opacity);
            overlay = overlay.linear(a, Collections.nCopies(bands, 0d));
        }
        final var gravity = Objects.requireNonNullElse(parameters.gravity(), Gravity.NORTH_WEST);
        final var x = gravity.left(image.getWidth(), overlay.getWidth())
                      + Objects.requireNonNullElse(parameters.x(), 0);
        final var y = gravity.top(image.getHeight(), overlay.getHeight())
                      + Objects.requireNonNullElse(parameters.y(), 0);
        final var mode = VipsBlendMode.valueOf(
                "BLEND_MODE_" + Objects.requireNonNullElse(parameters.mode(), Composite.Mode.OVER).name());
        final var result = image.composite2(overlay, mode, VipsOption.Int("x", x), VipsOption.Int("y", y));
        if (image.hasAlpha()) {
            return List.of(result);
        }
        // composite always adds an alpha; over an opaque image it is opaque, so drop it
        return List.of(result.extractBand(0, VipsOption.Int("n", VipsImages.bands(result) - 1)));
    }
}
