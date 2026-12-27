package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.enums.VipsInterpretation;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code colourspace}.
 */
@Component
class ColourspaceOperationType
        extends VipsImageOperationType<Colourspace> {

    static final String NAME = "colourspace";

    ColourspaceOperationType(final ImageService imageService) {
        super(NAME, Colourspace.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Colourspace parameters) {
        return List.of(image.colourspace(switch (Objects.requireNonNull(parameters.space(), "space")) {
            case SRGB -> VipsInterpretation.INTERPRETATION_sRGB;
            case B_W -> VipsInterpretation.INTERPRETATION_B_W;
            case CMYK -> VipsInterpretation.INTERPRETATION_CMYK;
            case RGB16 -> VipsInterpretation.INTERPRETATION_RGB16;
            case GREY16 -> VipsInterpretation.INTERPRETATION_GREY16;
        }));
    }
}
