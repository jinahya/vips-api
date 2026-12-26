package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.enums.VipsInterpretation;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code colourspace} to {@code b-w}.
 */
@Component
class GrayscaleOperationType
        extends VipsImageOperationType<Grayscale> {

    static final String NAME = "grayscale";

    GrayscaleOperationType(final ImageService imageService) {
        super(NAME, Grayscale.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Grayscale parameters) {
        return List.of(image.colourspace(VipsInterpretation.INTERPRETATION_B_W));
    }
}
