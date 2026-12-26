package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code gaussblur}.
 */
@Component
class BlurOperationType
        extends VipsImageOperationType<Blur> {

    static final String NAME = "blur";

    BlurOperationType(final ImageService imageService) {
        super(NAME, Blur.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Blur parameters) {
        return List.of(image.gaussblur(parameters.sigma()));
    }
}
