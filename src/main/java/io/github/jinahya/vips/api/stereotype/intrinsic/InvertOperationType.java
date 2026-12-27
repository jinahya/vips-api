package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code invert}.
 */
@Component
class InvertOperationType
        extends VipsImageOperationType<Invert> {

    static final String NAME = "invert";

    InvertOperationType(final ImageService imageService) {
        super(NAME, Invert.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Invert parameters) {
        return List.of(VipsImages.colourOnly(arena, image, VImage::invert));
    }
}
