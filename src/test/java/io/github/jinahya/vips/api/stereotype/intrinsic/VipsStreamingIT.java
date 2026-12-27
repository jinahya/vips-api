package io.github.jinahya.vips.api.stereotype.intrinsic;

import app.photofox.vipsffm.VImage;
import app.photofox.vipsffm.Vips;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIf("io.github.jinahya.vips.api.Libvips#available")
class VipsStreamingIT {

    @Test
    void leavesStorageStreamOpenAfterArenaCleanup() throws IOException {
        final var bytes = TestImages.png(32, 32);
        final var out = new ByteArrayOutputStream() {
            boolean closed;

            @Override
            public void close() {
                closed = true;
            }
        };
        Vips.run(arena -> assertThatCode(() -> VipsOutputs.encode(
                arena, VImage.newFromBytes(arena, bytes), "image/png", null, out)).doesNotThrowAnyException());
        assertThat(out.closed).isFalse();
        assertThat(out.size()).isPositive();
    }

    @Test
    void propagatesStorageFailureOutsideNativeCallback() throws IOException {
        final var bytes = TestImages.png(32, 32);
        final var failure = new IOException("storage full");
        final var out = new OutputStream() {
            @Override
            public void write(final int b) throws IOException {
                throw failure;
            }
        };
        Vips.run(arena -> assertThatThrownBy(() -> VipsOutputs.encode(
                arena, VImage.newFromBytes(arena, bytes), "image/png", null, out)).isSameAs(failure));
    }
}
