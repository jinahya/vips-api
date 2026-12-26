package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code sharpen}.
 */
@Component
class SharpenOperationType
        extends VipsImageOperationType<Sharpen> {

    static final String NAME = "sharpen";

    SharpenOperationType(final ImageService imageService) {
        super(NAME, Sharpen.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Sharpen parameters) {
        final var sigma = parameters.sigma();
        return List.of(sigma == null ? image.sharpen() : image.sharpen(VipsOption.Double("sigma", sigma)));
    }
}
