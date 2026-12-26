package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VSource;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsInteresting;
import app.photofox.vipsffm.enums.VipsSize;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.util.List;

/**
 * The {@value #NAME} operation type: libvips' {@code thumbnail}, which shrinks on load (JPEG, WebP, HEIF) so even very
 * large images are never fully decoded.
 */
@Component
class ThumbnailOperationType
        extends VipsImageOperationType<Thumbnail> {

    /**
     * The name of this operation type.
     */
    static final String NAME = "thumbnail";

    /**
     * The height passed to libvips when none is requested: libvips' maximum coordinate, so the width alone decides.
     */
    private static final int UNBOUNDED_HEIGHT = 10_000_000;

    private static VipsSize size(final Thumbnail.@Nullable Size size) {
        return switch (size == null ? Thumbnail.Size.DOWN : size) {
            case UP -> VipsSize.SIZE_UP;
            case DOWN -> VipsSize.SIZE_DOWN;
            case BOTH -> VipsSize.SIZE_BOTH;
            case FORCE -> VipsSize.SIZE_FORCE;
        };
    }

    private static VipsInteresting crop(final Thumbnail.@Nullable Crop crop) {
        return switch (crop == null ? Thumbnail.Crop.NONE : crop) {
            case NONE -> VipsInteresting.INTERESTING_NONE;
            case CENTRE -> VipsInteresting.INTERESTING_CENTRE;
            case ENTROPY -> VipsInteresting.INTERESTING_ENTROPY;
            case ATTENTION -> VipsInteresting.INTERESTING_ATTENTION;
            case LOW -> VipsInteresting.INTERESTING_LOW;
            case HIGH -> VipsInteresting.INTERESTING_HIGH;
            case ALL -> VipsInteresting.INTERESTING_ALL;
        };
    }

    ThumbnailOperationType(final ImageService imageService) {
        super(NAME, Thumbnail.class, imageService);
    }

    /**
     * Loads the thumbnail directly (shrink on load; libvips' {@code thumbnail} also rotates it upright).
     */
    @Override
    protected VImage load(final Arena arena, final VSource source, final Thumbnail parameters) {
        final var height = parameters.height();
        return VImage.thumbnailSource(
                arena,
                source,
                parameters.width(),
                VipsOption.Int("height", height == null ? UNBOUNDED_HEIGHT : height),
                VipsOption.Enum("size", size(parameters.size())),
                VipsOption.Enum("crop", crop(parameters.crop()))
        );
    }

    @Override
    protected List<VImage> process(final Arena arena, final VImage image, final Thumbnail parameters) {
        return List.of(image);
    }
}
