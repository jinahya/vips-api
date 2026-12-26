package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code extract_area}.
 */
@Component
class CropOperationType
        extends VipsImageOperationType<Crop> {

    static final String NAME = "crop";

    CropOperationType(final ImageService imageService) {
        super(NAME, Crop.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Crop parameters) {
        // long arithmetic: left + width may overflow int
        if ((long) parameters.left() + parameters.width() > image.getWidth()
            || (long) parameters.top() + parameters.height() > image.getHeight()) {
            throw new IllegalArgumentException(
                    "the area (" + parameters.left() + "," + parameters.top() + " " + parameters.width() + "x"
                    + parameters.height() + ") is not inside the image (" + image.getWidth() + "x"
                    + image.getHeight() + ")");
        }
        return List.of(image.extractArea(parameters.left(), parameters.top(), parameters.width(),
                                         parameters.height()));
    }
}
