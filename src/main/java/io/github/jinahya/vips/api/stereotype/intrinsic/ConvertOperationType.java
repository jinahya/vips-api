package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: the image as it is, in another format.
 */
@Component
class ConvertOperationType
        extends VipsImageOperationType<Convert> {

    static final String NAME = "convert";

    ConvertOperationType(final ImageService imageService) {
        super(NAME, Convert.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Convert parameters) {
        return List.of(image);
    }
}
