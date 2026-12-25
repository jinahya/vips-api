package io.github.jinahya.vips.api.web.bind;

import io.github.jinahya.vips.api.stereotype.ImageService;
import io.github.jinahya.vips.api.stereotype.ImageSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@SpringBootTest
@AutoConfigureMockMvc
class ImagesControllerTest {

    @Test
    void createOne_201_andServiceReadsTheBody() throws Exception {
        final var body = new byte[1024 * 1024];
        ThreadLocalRandom.current().nextBytes(body);
        final var read = new AtomicReference<byte[]>();
        given(imageService.create(any(ImageSource.class))).willAnswer(i -> {
            final ImageSource source = i.getArgument(0);
            assertThat(source.type().equalsTypeAndSubtype(MediaType.IMAGE_PNG)).isTrue(); // MockMvc appends a charset
            read.set(source.content().readAllBytes());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").contentType(MediaType.IMAGE_PNG).content(body))
                .hasStatus(HttpStatus.CREATED)
                .headers().hasValue(HttpHeaders.LOCATION, "http://localhost/images/some-id");
        assertThat(read.get()).isEqualTo(body);
    }

    @Test
    void createOne_415_whenContentTypeIsNotAnImage() {
        assertThat(mvc.post().uri("/images").contentType(MediaType.TEXT_PLAIN).content("x"))
                .hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ImageService imageService;
}
