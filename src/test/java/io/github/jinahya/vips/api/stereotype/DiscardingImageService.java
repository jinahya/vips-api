package io.github.jinahya.vips.api.stereotype;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;

/**
 * A test-only {@link ImageService} that reads and discards the content, so the test host can start.
 */
@Component
class DiscardingImageService implements ImageService {

    @Override
    public String create(final ImageSource source) throws IOException {
        source.content().transferTo(OutputStream.nullOutputStream());
        return UUID.randomUUID().toString();
    }
}
