package io.github.jinahya.vips.api.stereotype.intrinsic;

import io.github.jinahya.vips.api.stereotype.ImageContent;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A test-only {@link ImageService} keeping images in memory. Not a bean; tests create it.
 */
class InMemoryImageService
        implements ImageService {

    record Stored(@Nullable String type, @Nullable String filename, byte[] bytes) {

    }

    @Override
    public String create(final ImageContent content) throws IOException {
        final var id = UUID.randomUUID().toString();
        images.put(id, new Stored(content.type(), content.filename(), content.content().readAllBytes()));
        return id;
    }

    @Override
    public boolean exists(final String id) {
        return images.containsKey(id);
    }

    @Override
    public Optional<ImageContent> read(final String id) {
        return Optional.ofNullable(images.get(id)).map(s -> new ImageContent(
                s.type(), (long) s.bytes().length, s.filename(), new ByteArrayInputStream(s.bytes())));
    }

    @Override
    public boolean update(final String id, final ImageContent content) throws IOException {
        if (!images.containsKey(id)) {
            return false;
        }
        images.put(id, new Stored(content.type(), content.filename(), content.content().readAllBytes()));
        return true;
    }

    @Override
    public boolean delete(final String id) {
        return images.remove(id) != null;
    }

    Stored stored(final String id) {
        return images.get(id);
    }

    private final Map<String, Stored> images = new ConcurrentHashMap<>();
}
