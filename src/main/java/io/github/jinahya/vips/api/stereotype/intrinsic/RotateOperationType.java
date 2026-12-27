package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsAngle;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code rot} for multiples of 90 degrees, {@code rotate} otherwise.
 */
@Component
class RotateOperationType
        extends VipsImageOperationType<Rotate> {

    static final String NAME = "rotate";

    RotateOperationType(final ImageService imageService) {
        super(NAME, Rotate.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Rotate parameters) {
        final var angle = parameters.angle();
        if (angle % 90 == 0) {
            final var quarters = Math.floorMod((int) angle / 90, 4);
            return List.of(switch (quarters) {
                case 0 -> image;
                case 1 -> image.rot(VipsAngle.ANGLE_D90);
                case 2 -> image.rot(VipsAngle.ANGLE_D180);
                default -> image.rot(VipsAngle.ANGLE_D270);
            });
        }
        final var background = parameters.background();
        if (background == null) {
            return List.of(image.rotate(angle));
        }
        final var source = VipsImages.alphaFor(image, background);
        return List.of(source.rotate(angle, VipsOption.ArrayDouble("background", VipsImages.pixel(source, background))));
    }
}
