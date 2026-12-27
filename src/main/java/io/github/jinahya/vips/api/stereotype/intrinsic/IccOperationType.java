package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsIntent;
import app.photofox.vipsffm.enums.VipsInterpretation;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;
import java.util.Objects;

/**
 * The {@value #NAME} operation type: libvips' {@code icc_transform}.
 */
@Component
class IccOperationType
        extends VipsImageOperationType<Icc> {

    static final String NAME = "icc";

    IccOperationType(final ImageService imageService) {
        super(NAME, Icc.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Icc parameters) {
        final var profile = Objects.requireNonNull(parameters.profile(), "profile");
        final var intent = switch (Objects.requireNonNullElse(parameters.intent(), Icc.Intent.RELATIVE)) {
            case PERCEPTUAL -> VipsIntent.INTENT_PERCEPTUAL;
            case RELATIVE -> VipsIntent.INTENT_RELATIVE;
            case SATURATION -> VipsIntent.INTENT_SATURATION;
            case ABSOLUTE -> VipsIntent.INTENT_ABSOLUTE;
        };
        final var fallback = VipsImages.is(image, VipsInterpretation.INTERPRETATION_CMYK) ? "cmyk" : "srgb";
        return List.of(image.iccTransform(
                profile.builtin,
                VipsOption.Boolean("embedded", true),             // the embedded profile, if any,
                VipsOption.String("input_profile", fallback),     // else this one
                VipsOption.Enum("intent", intent)));
    }
}
