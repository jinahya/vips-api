package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code embed}.
 */
@Component
class PadOperationType
        extends VipsImageOperationType<Pad> {

    static final String NAME = "pad";

    /**
     * Places the specified image at the specified offset on a canvas of the specified size, filling the rest as
     * specified; shared with {@code canvas}.
     */
    static VImage embed(final VImage image, final int left, final int top, final int width, final int height,
                        final Extend extend, final @Nullable String background) {
        VipsImages.checkDimensions(width, height);
        if (extend == Extend.BACKGROUND && background != null) {
            final var source = VipsImages.alphaFor(image, background);
            return source.embed(left, top, width, height,
                                VipsOption.Enum("extend", extend.extend),
                                VipsOption.ArrayDouble("background", VipsImages.pixel(source, background)));
        }
        return image.embed(left, top, width, height, VipsOption.Enum("extend", extend.extend));
    }

    PadOperationType(final ImageService imageService) {
        super(NAME, Pad.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Pad parameters) {
        final int top = Objects.requireNonNullElse(parameters.top(), 0);
        final int right = Objects.requireNonNullElse(parameters.right(), 0);
        final int bottom = Objects.requireNonNullElse(parameters.bottom(), 0);
        final int left = Objects.requireNonNullElse(parameters.left(), 0);
        return List.of(embed(image, left, top, image.getWidth() + left + right, image.getHeight() + top + bottom,
                             Objects.requireNonNullElse(parameters.extend(), Extend.BACKGROUND),
                             parameters.background()));
    }
}
