package io.github.jinahya.vips.api.stereotype.intrinsic;

import io.github.jinahya.vips.api.stereotype.ImageContent;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageWriterTest {

    @Test
    void stagesOnCallingThreadAndPublishesOnlyCompleteWrites() throws IOException {
        final var service = new InMemoryImageService() {
            int calls;

            @Override
            public String create(final ImageContent content) throws IOException {
                calls++;
                assertThat(content.length()).isEqualTo(3L);
                assertThat(content.filename()).isEqualTo("test.png");
                return super.create(content);
            }
        };
        final var thread = Thread.currentThread();
        final var failure = new IOException("interrupted");
        assertThatThrownBy(() -> service.create("image/png", null, out -> {
            out.write(1);
            throw failure;
        })).isSameAs(failure);
        assertThat(service.calls).isZero();
        final var id = service.create("image/png", "test.png", out -> {
            assertThat(Thread.currentThread()).isSameAs(thread);
            out.write(new byte[]{1, 2, 3});
        });
        assertThat(service.calls).isOne();
        try (var input = service.read(id).orElseThrow().content()) {
            assertThat(input.readAllBytes()).containsExactly(1, 2, 3);
        }
    }
}
