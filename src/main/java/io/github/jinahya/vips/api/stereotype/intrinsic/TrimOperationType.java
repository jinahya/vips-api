package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code find_trim}, then {@code extract_area}.
 */
@Component
class TrimOperationType
        extends VipsImageOperationType<Trim> {

    static final String NAME = "trim";

    static final double DEFAULT_THRESHOLD = 10;

    TrimOperationType(final ImageService imageService) {
        super(NAME, Trim.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Trim parameters) {
        // find_trim compares the colour bands only
        final var colour = image.hasAlpha()
                           ? image.extractBand(0, VipsOption.Int("n", VipsImages.bands(image) - 1))
                           : image;
        final var background = parameters.background() == null
                               ? colour.getpoint(0, 0)
                               : VipsImages.pixel(colour, parameters.background());
        final var threshold = Objects.requireNonNullElse(parameters.threshold(), DEFAULT_THRESHOLD);
        final var trim = colour.findTrim(
                VipsOption.Double("threshold", VipsImages.is16Bit(colour) ? threshold * 257 : threshold),
                VipsOption.ArrayDouble("background", background));
        if (trim.width() <= 0 || trim.height() <= 0) {
            return List.of(image); // all background: nothing would be left
        }
        return List.of(image.extractArea(trim.left(), trim.top(), trim.width(), trim.height()));
    }
}
