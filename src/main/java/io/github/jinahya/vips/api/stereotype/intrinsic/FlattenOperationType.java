package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code flatten}.
 */
@Component
class FlattenOperationType
        extends VipsImageOperationType<Flatten> {

    static final String NAME = "flatten";

    static final String WHITE = "#FFFFFF";

    FlattenOperationType(final ImageService imageService) {
        super(NAME, Flatten.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Flatten parameters) {
        if (!image.hasAlpha()) {
            return List.of(image);
        }
        final var pixel = VipsImages.pixel(image, Objects.requireNonNullElse(parameters.background(), WHITE));
        return List.of(image.flatten(
                VipsOption.ArrayDouble("background", pixel.subList(0, pixel.size() - 1)))); // without the alpha
    }
}
