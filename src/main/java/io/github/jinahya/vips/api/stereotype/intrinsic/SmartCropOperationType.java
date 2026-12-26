package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsInteresting;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code smartcrop}.
 */
@Component
class SmartCropOperationType
        extends VipsImageOperationType<SmartCrop> {

    static final String NAME = "smartcrop";

    private static VipsInteresting interesting(final SmartCrop.@Nullable Focus focus) {
        return switch (focus == null ? SmartCrop.Focus.ATTENTION : focus) {
            case CENTRE -> VipsInteresting.INTERESTING_CENTRE;
            case ENTROPY -> VipsInteresting.INTERESTING_ENTROPY;
            case ATTENTION -> VipsInteresting.INTERESTING_ATTENTION;
            case LOW -> VipsInteresting.INTERESTING_LOW;
            case HIGH -> VipsInteresting.INTERESTING_HIGH;
        };
    }

    SmartCropOperationType(final ImageService imageService) {
        super(NAME, SmartCrop.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final SmartCrop parameters) {
        if (parameters.width() > image.getWidth() || parameters.height() > image.getHeight()) {
            throw new IllegalArgumentException(
                    "the size (" + parameters.width() + "x" + parameters.height() + ") does not fit inside the image ("
                    + image.getWidth() + "x" + image.getHeight() + ")");
        }
        return List.of(image.smartcrop(parameters.width(), parameters.height(),
                                       VipsOption.Enum("interesting", interesting(parameters.focus()))));
    }
}
