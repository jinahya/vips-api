package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.ArrayList;
import java.util.List;

/**
 * The {@value #NAME} operation type: repeated libvips {@code extract_area}s, top to bottom. Asynchronous, as it may
 * create many images.
 */
@Component
class SplitOperationType
        extends VipsImageOperationType<Split> {

    static final String NAME = "split";

    SplitOperationType(final ImageService imageService) {
        super(NAME, Split.class, imageService);
    }

    @Override
    public boolean asynchronous() {
        return true;
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Split parameters) {
        final var width = image.getWidth();
        final var height = image.getHeight();
        final var maxHeight = parameters.maxHeight();
        final var count = (height + maxHeight - 1L) / maxHeight;
        if (count > MAX_OUTPUTS) {
            throw new IllegalArgumentException(
                    "splitting the image (" + height + " high) by " + maxHeight + " would create " + count
                    + " images; at most " + MAX_OUTPUTS + " are allowed");
        }
        final var pieces = new ArrayList<VImage>((int) count);
        for (int top = 0; top < height; top += maxHeight) {
            pieces.add(image.extractArea(0, top, width, Math.min(maxHeight, height - top)));
        }
        return pieces;
    }
}
