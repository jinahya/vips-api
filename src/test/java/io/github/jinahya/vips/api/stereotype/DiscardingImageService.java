package io.github.jinahya.vips.api.stereotype;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Optional;
import java.util.UUID;

/**
 * A test-only {@link ImageService} that reads and discards the content, and finds nothing, so the test host can start.
 */
@Component
class DiscardingImageService
        implements ImageService {

    @Override
    public String create(final ImageContent content) throws IOException {
        content.content().transferTo(OutputStream.nullOutputStream());
        return UUID.randomUUID().toString();
    }

    @Override
    public boolean exists(final String id) {
        return false;
    }

    @Override
    public Optional<ImageContent> read(final String id) {
        return Optional.empty();
    }

    @Override
    public boolean update(final String id, final ImageContent content) {
        return false;
    }

    @Override
    public boolean delete(final String id) {
        return false;
    }
}
