package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code gravity} (an {@code embed} at the offset the gravity gives).
 */
@Component
class CanvasOperationType
        extends VipsImageOperationType<Canvas> {

    static final String NAME = "canvas";

    CanvasOperationType(final ImageService imageService) {
        super(NAME, Canvas.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Canvas parameters) {
        final var gravity = Objects.requireNonNullElse(parameters.gravity(), Gravity.CENTRE);
        final var width = parameters.width();
        final var height = parameters.height();
        return List.of(PadOperationType.embed(
                image, gravity.left(width, image.getWidth()), gravity.top(height, image.getHeight()), width, height,
                Objects.requireNonNullElse(parameters.extend(), Extend.BACKGROUND), parameters.background()));
    }
}
