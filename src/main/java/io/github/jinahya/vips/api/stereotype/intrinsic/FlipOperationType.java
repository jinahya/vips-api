package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.enums.VipsDirection;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code flip}.
 */
@Component
class FlipOperationType
        extends VipsImageOperationType<Flip> {

    static final String NAME = "flip";

    FlipOperationType(final ImageService imageService) {
        super(NAME, Flip.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Flip parameters) {
        return List.of(image.flip(switch (Objects.requireNonNull(parameters.direction(), "direction")) {
            case HORIZONTAL -> VipsDirection.DIRECTION_HORIZONTAL;
            case VERTICAL -> VipsDirection.DIRECTION_VERTICAL;
        }));
    }
}
