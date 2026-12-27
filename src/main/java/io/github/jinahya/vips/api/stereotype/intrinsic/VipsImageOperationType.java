package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.VSource;
import app.photofox.vipsffm.Vips;
import io.github.jinahya.vips.api.stereotype.ImageContent;
import io.github.jinahya.vips.api.stereotype.ImageOperationType;
import io.github.jinahya.vips.api.stereotype.ImageService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A base for operation types backed by libvips: it reads the source image, transforms it with
 * {@link #process(Arena, VImage, OutputParameters)}, then encodes and stores each resulting image, in order.
 * <p>
 * All the libvips work of one application is one {@code Vips.run} on the calling thread. The source is streamed from
 * the {@link ImageService} into libvips; each output is written through the storage service before the next is encoded.
 * Outputs stored before a failure are not removed.
 * <p>
 * A type that needs more images than the one it is applied to (e.g. an overlay) names them in
 * {@link #inputs(OutputParameters)} and receives them, loaded in the same {@code Vips.run}, in
 * {@link #process(Arena, VImage, List, OutputParameters)}.
 * <p>
 * Subclasses must not touch vips-ffm while being constructed (beans are created without libvips).
 *
 * @param <P> the type of the parameters; a record free of vips-ffm types.
 */
public abstract class VipsImageOperationType<P extends OutputParameters>
        implements ImageOperationType<P> {

    /**
     * The maximum number of images one operation may create.
     */
    public static final int MAX_OUTPUTS = 100;

    /**
     * Creates a new instance.
     *
     * @param name           the name of the operation type.
     * @param parametersType the type of the parameters.
     * @param imageService   the image service the source is read from, and outputs are stored to.
     */
    protected VipsImageOperationType(final String name, final Class<P> parametersType,
                                     final ImageService imageService) {
        super();
        this.name = Objects.requireNonNull(name, "name is null");
        this.parametersType = Objects.requireNonNull(parametersType, "parametersType is null");
        this.imageService = Objects.requireNonNull(imageService, "imageService is null");
    }

    // -----------------------------------------------------------------------------------------------------------------
    @Override
    public final String name() {
        return name;
    }

    @Override
    public final Class<P> parametersType() {
        return parametersType;
    }

    @Override
    public final List<String> apply(final String imageId, final P parameters) throws IOException {
        final var source = imageService.read(imageId)
                .orElseThrow(() -> new NoSuchElementException("no image identified by '" + imageId + "'"));
        final var format = VipsOutputs.format(parameters.format(), source.type());
        final var suffix = VipsOutputs.suffix(format);
        final var ids = new ArrayList<String>();
        final var others = new ArrayList<ImageContent>();
        try (var input = source.content()) {
            for (final var otherId : inputs(parameters)) {
                others.add(imageService.read(otherId).orElseThrow(
                        () -> new NoSuchElementException("no image identified by '" + otherId + "'")));
            }
            Vips.run(arena -> {
                final var image = load(arena, VSource.newFromInputStream(arena, input), parameters);
                final var inputs = new ArrayList<VImage>(others.size());
                for (final var other : others) {
                    inputs.add(load(arena, VSource.newFromInputStream(arena, other.content()), parameters));
                }
                final var outputs = process(arena, image, List.copyOf(inputs), parameters);
                if (outputs.isEmpty() || outputs.size() > MAX_OUTPUTS) {
                    throw new IllegalArgumentException(
                            "the operation would create " + outputs.size() + " images; 1.." + MAX_OUTPUTS
                            + " are allowed");
                }
                for (int i = 0; i < outputs.size(); i++) {
                    final var result = outputs.get(i);
                    final var filename = VipsOutputs.filename(source.filename(), suffix, i, outputs.size());
                    try {
                        ids.add(imageService.create(format, filename,
                                                    out -> VipsOutputs.encode(arena, result, format, parameters.quality(), out)));
                    } catch (final IOException ioe) {
                        throw new UncheckedIOException(ioe); // the callback can't throw checked exceptions
                    }
                }
            });
        } catch (final UncheckedIOException uioe) {
            throw uioe.getCause();
        } finally {
            for (final var other : others) {
                other.content().close();
            }
        }
        return List.copyOf(ids);
    }

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Loads the source image. The default loads it and rotates it upright (EXIF orientation).
     *
     * @param arena      the arena of the current {@code Vips.run}.
     * @param source     the source.
     * @param parameters the parameters.
     * @return the loaded image.
     */
    protected VImage load(final Arena arena, final VSource source, final P parameters) {
        return VImage.newFromSource(arena, source).autorot();
    }

    /**
     * Returns the identifiers of the other images this operation needs, in order; they are loaded (with
     * {@link #load(Arena, VSource, OutputParameters)}) and passed to
     * {@link #process(Arena, VImage, List, OutputParameters)}. The default returns none.
     *
     * @param parameters the parameters.
     * @return the identifiers of the other images; the operation fails if one is missing.
     */
    protected List<String> inputs(final P parameters) {
        return List.of();
    }

    /**
     * Transforms the specified image, with the other images named by {@link #inputs(OutputParameters)}, into the
     * resulting images, in order. The default ignores the other images and calls
     * {@link #process(Arena, VImage, OutputParameters)}.
     *
     * @param arena      the arena of the current {@code Vips.run}.
     * @param image      the loaded image.
     * @param inputs     the other images, loaded, in the order of {@link #inputs(OutputParameters)}.
     * @param parameters the parameters.
     * @return the resulting images, at least one and at most {@value #MAX_OUTPUTS}.
     * @throws IllegalArgumentException if the parameters don't fit the images; the operation fails with its message.
     */
    protected List<VImage> process(final Arena arena, final VImage image, final List<VImage> inputs,
                                   final P parameters) {
        return process(arena, image, parameters);
    }

    /**
     * Transforms the specified image into the resulting images, in order.
     *
     * @param arena      the arena of the current {@code Vips.run}.
     * @param image      the loaded image.
     * @param parameters the parameters.
     * @return the resulting images, at least one and at most {@value #MAX_OUTPUTS}.
     * @throws IllegalArgumentException if the parameters don't fit the image (e.g. a crop outside it); the operation
     *                                  fails with its message.
     */
    protected abstract List<VImage> process(Arena arena, VImage image, P parameters);

    // -----------------------------------------------------------------------------------------------------------------
    private final String name;

    private final Class<P> parametersType;

    private final ImageService imageService;
}
