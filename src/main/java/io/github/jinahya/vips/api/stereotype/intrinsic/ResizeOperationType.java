package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsKernel;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code resize}.
 */
@Component
class ResizeOperationType
        extends VipsImageOperationType<Resize> {

    static final String NAME = "resize";

    private static VipsKernel kernel(final Resize.@Nullable Kernel kernel) {
        return switch (kernel == null ? Resize.Kernel.LANCZOS3 : kernel) {
            case NEAREST -> VipsKernel.KERNEL_NEAREST;
            case LINEAR -> VipsKernel.KERNEL_LINEAR;
            case CUBIC -> VipsKernel.KERNEL_CUBIC;
            case MITCHELL -> VipsKernel.KERNEL_MITCHELL;
            case LANCZOS2 -> VipsKernel.KERNEL_LANCZOS2;
            case LANCZOS3 -> VipsKernel.KERNEL_LANCZOS3;
        };
    }

    ResizeOperationType(final ImageService imageService) {
        super(NAME, Resize.class, imageService);
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Resize parameters) {
        final var scale = parameters.scale();
        final var vscale = parameters.vscale() == null ? scale : parameters.vscale();
        final var width = Math.round(image.getWidth() * scale);
        final var height = Math.round(image.getHeight() * vscale);
        if ((scale > 1 || vscale > 1)
            && (width > OutputParameters.MAX_DIMENSION || height > OutputParameters.MAX_DIMENSION)) {
            throw new IllegalArgumentException(
                    "the resized image (" + width + "x" + height + ") would exceed "
                    + OutputParameters.MAX_DIMENSION + " pixels on a side");
        }
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("the resized image (" + width + "x" + height + ") would be empty");
        }
        return List.of(image.resize(scale,
                                    VipsOption.Double("vscale", vscale),
                                    VipsOption.Enum("kernel", kernel(parameters.kernel()))));
    }
}
