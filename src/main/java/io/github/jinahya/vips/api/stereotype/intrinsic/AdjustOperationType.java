package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsBandFormat;
import app.photofox.vipsffm.enums.VipsInterpretation;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code colourspace} and {@code linear} (saturation, hue, brightness,
 * contrast) and {@code gamma}.
 */
@Component
class AdjustOperationType
        extends VipsImageOperationType<Adjust> {

    static final String NAME = "adjust";

    AdjustOperationType(final ImageService imageService) {
        super(NAME, Adjust.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Adjust parameters) {
        final double brightness = Objects.requireNonNullElse(parameters.brightness(), 1d);
        final double contrast = Objects.requireNonNullElse(parameters.contrast(), 1d);
        final double saturation = Objects.requireNonNullElse(parameters.saturation(), 1d);
        final double hue = Objects.requireNonNullElse(parameters.hue(), 0d);
        final double gamma = Objects.requireNonNullElse(parameters.gamma(), 1d);
        return List.of(VipsImages.colourOnly(arena, image, colour -> {
            final var sixteen = VipsImages.is16Bit(colour);
            final var grey = VipsImages.bands(colour) < 3;
            var result = colour;
            if ((saturation != 1 || hue != 0) && !grey) {
                final var back = sixteen
                                 ? VipsInterpretation.INTERPRETATION_RGB16
                                 : VipsInterpretation.INTERPRETATION_sRGB;
                result = result.colourspace(VipsInterpretation.INTERPRETATION_LCH)
                        .linear(List.of(1d, saturation, 1d), List.of(0d, 0d, hue))
                        .colourspace(back);
            }
            if (brightness != 1 || contrast != 1) {
                // ((v - middle) * contrast + middle) * brightness
                final var middle = sixteen ? 32768d : 128d;
                final var bands = VipsImages.bands(result);
                result = result.linear(Collections.nCopies(bands, contrast * brightness),
                                       Collections.nCopies(bands, middle * (1 - contrast) * brightness));
            }
            if (result != colour) {
                // back to the original band format (cast clips out-of-range values), before gamma, which scales by
                // the format's maximum
                result = result.cast(sixteen ? VipsBandFormat.FORMAT_USHORT : VipsBandFormat.FORMAT_UCHAR);
            }
            if (gamma != 1) {
                result = result.gamma(VipsOption.Double("exponent", gamma));
            }
            return result;
        }));
    }
}
