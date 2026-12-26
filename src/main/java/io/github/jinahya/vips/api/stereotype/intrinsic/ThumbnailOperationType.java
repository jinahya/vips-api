package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VSource;
import app.photofox.vipsffm.Vips;
import app.photofox.vipsffm.VipsOption;
import app.photofox.vipsffm.enums.VipsInteresting;
import app.photofox.vipsffm.enums.VipsSize;
import io.github.jinahya.vips.api.stereotype.ImageContent;
import io.github.jinahya.vips.api.stereotype.ImageOperationType;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * The {@value #NAME} operation type: libvips' {@code thumbnail}, which shrinks on load (JPEG, WebP, HEIF) so even very
 * large images are never fully decoded.
 * <p>
 * The source is streamed from the {@link ImageService} into libvips; the (small) encoded thumbnail is copied out of the
 * {@code Vips.run} callback as bytes and stored as a new image.
 */
@Component
class ThumbnailOperationType
        implements ImageOperationType<Thumbnail> {

    /**
     * The name of this operation type.
     */
    static final String NAME = "thumbnail";

    /**
     * The height passed to libvips when none is requested: libvips' maximum coordinate, so the width alone decides.
     */
    private static final int UNBOUNDED_HEIGHT = 10_000_000;

    private static final String DEFAULT_FORMAT = "image/jpeg";

    /**
     * Supported output formats: media type to libvips' save suffix (also the file extension).
     */
    private static final Map<String, String> SUFFIXES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/avif", ".avif",
            "image/gif", ".gif"
    );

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

    /**
     * Returns the output format: the requested one, else the source's when supported, else {@value #DEFAULT_FORMAT}.
     */
    static String format(final @Nullable String requested, final @Nullable String source) {
        if (requested != null) {
            return requested;
        }
        return source != null && SUFFIXES.containsKey(source) ? source : DEFAULT_FORMAT;
    }

    /**
     * Returns the specified file name with its extension replaced by the specified suffix.
     */
    static @Nullable String filename(final @Nullable String source, final String suffix) {
        if (source == null) {
            return null;
        }
        final var dot = source.lastIndexOf('.');
        return (dot > 0 ? source.substring(0, dot) : source) + suffix;
    }

    // -----------------------------------------------------------------------------------------------------------------
    ThumbnailOperationType(final ImageService imageService) {
        super();
        this.imageService = imageService;
    }

    // -----------------------------------------------------------------------------------------------------------------
    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Class<Thumbnail> parametersType() {
        return Thumbnail.class;
    }

    @Override
    public List<String> apply(final String imageId, final Thumbnail parameters) throws Exception {
        final var source = imageService.read(imageId)
                .orElseThrow(() -> new NoSuchElementException("no image identified by '" + imageId + "'"));
        final var format = format(parameters.format(), source.type());
        final var suffix = SUFFIXES.get(format);
        final var output = new ByteArrayOutputStream();
        try (var input = source.content()) {
            Vips.run(arena -> {
                final var height = parameters.height();
                final var image = VImage.thumbnailSource(
                        arena,
                        VSource.newFromInputStream(arena, input),
                        parameters.width(),
                        VipsOption.Int("height", height == null ? UNBOUNDED_HEIGHT : height),
                        VipsOption.Enum("size", size(parameters.size())),
                        VipsOption.Enum("crop", crop(parameters.crop()))
                );
                final var options = new ArrayList<VipsOption>();
                options.add(VipsOption.Boolean("strip", true)); // no metadata (e.g. GPS) in thumbnails
                final var quality = parameters.quality();
                if (quality != null && !format.equals("image/png") && !format.equals("image/gif")) {
                    options.add(VipsOption.Int("Q", quality));
                }
                image.writeToStream(output, suffix, options.toArray(VipsOption[]::new));
            });
        }
        final var bytes = output.toByteArray();
        final var id = imageService.create(new ImageContent(
                format, (long) bytes.length, filename(source.filename(), suffix), new ByteArrayInputStream(bytes)));
        return List.of(id);
    }

    // -----------------------------------------------------------------------------------------------------------------
    private final ImageService imageService;
}
