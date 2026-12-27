package io.github.jinahya.vips.api.web.bind;

import com.jayway.jsonpath.JsonPath;
import io.github.jinahya.vips.api.stereotype.ImageOperationType;
import io.github.jinahya.vips.api.stereotype.ImageService;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

/**
 * Tests {@link ImageOperationsController} with stand-in operation types (no libvips needed).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ImageOperationsControllerTest {

    record EchoParameters(@Positive int count) {

    }

    /**
     * Creates {@code count} images synchronously.
     */
    static class EchoType
            implements ImageOperationType<EchoParameters> {

        @Override
        public String name() {
            return "test-echo";
        }

        @Override
        public Class<EchoParameters> parametersType() {
            return EchoParameters.class;
        }

        @Override
        public List<String> apply(final String imageId, final EchoParameters parameters) {
            return java.util.stream.IntStream.rangeClosed(1, parameters.count())
                    .mapToObj(i -> imageId + "-" + i)
                    .toList();
        }
    }

    /**
     * Creates one image asynchronously, once {@link #LATCH} is released.
     */
    static class SlowType
            implements ImageOperationType<EchoParameters> {

        static final CountDownLatch LATCH = new CountDownLatch(1);

        @Override
        public String name() {
            return "test-slow";
        }

        @Override
        public Class<EchoParameters> parametersType() {
            return EchoParameters.class;
        }

        @Override
        public boolean asynchronous() {
            return true;
        }

        @Override
        public List<String> apply(final String imageId, final EchoParameters parameters) throws Exception {
            assertThat(LATCH.await(10, TimeUnit.SECONDS)).isTrue();
            return List.of(imageId + "-slow");
        }
    }

    /**
     * Always fails.
     */
    static class FailingType
            implements ImageOperationType<EchoParameters> {

        @Override
        public String name() {
            return "test-failing";
        }

        @Override
        public Class<EchoParameters> parametersType() {
            return EchoParameters.class;
        }

        @Override
        public List<String> apply(final String imageId, final EchoParameters parameters) throws IOException {
            throw new IOException("boom");
        }
    }

    @TestConfiguration
    static class Types {

        @Bean
        EchoType echoType() {
            return new EchoType();
        }

        @Bean
        SlowType slowType() {
            return new SlowType();
        }

        @Bean
        FailingType failingType() {
            return new FailingType();
        }
    }

    // -----------------------------------------------------------------------------------------------------------------
    @Test
    void createOne_201_synchronous_succeededWithOrderedResults() throws Exception {
        given(imageService.exists("img")).willReturn(true);
        final var result = mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                .content("""
                                 {"type": "test-echo", "parameters": {"count": 3}}""")
                .exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        final var location = result.getResponse().getHeader(HttpHeaders.LOCATION);
        final var id = JsonPath.<String>read(result.getResponse().getContentAsString(), "$.id");
        assertThat(location).isEqualTo("http://localhost/images/img/operations/" + id);
        assertThat(result.getResponse().getHeader(HttpHeaders.CONTENT_LOCATION)).isEqualTo(location);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("SUCCEEDED");
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("test-echo");
        assertThat(result).bodyJson().extractingPath("$.parameters.count").isEqualTo(3);
        assertThat(result).bodyJson().extractingPath("$.results").isEqualTo(List.of("img-1", "img-2", "img-3"));
        // the operation can be read back, terminal, so no Retry-After
        assertThat(mvc.get().uri("/images/img/operations/" + id))
                .hasStatusOk()
                .doesNotContainHeader(HttpHeaders.RETRY_AFTER)
                .bodyJson().extractingPath("$.status").isEqualTo("SUCCEEDED");
    }

    @Test
    void createOne_201_asynchronous_pendingThenSucceeded() throws Exception {
        given(imageService.exists("img")).willReturn(true);
        final var result = mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                .content("""
                                 {"type": "test-slow", "parameters": {"count": 1}}""")
                .exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        final var id = JsonPath.<String>read(result.getResponse().getContentAsString(), "$.id");
        assertThat(JsonPath.<String>read(result.getResponse().getContentAsString(), "$.status"))
                .isIn("PENDING", "RUNNING");
        assertThat(mvc.get().uri("/images/img/operations/" + id))
                .hasStatusOk()
                .hasHeader(HttpHeaders.RETRY_AFTER, "1");
        SlowType.LATCH.countDown();
        String status = null;
        for (int i = 0; i < 100 && !"SUCCEEDED".equals(status); i++) {
            Thread.sleep(50L);
            status = JsonPath.read(mvc.get().uri("/images/img/operations/" + id).exchange().getResponse()
                                           .getContentAsString(), "$.status");
        }
        assertThat(status).isEqualTo("SUCCEEDED");
        assertThat(mvc.get().uri("/images/img/operations/" + id))
                .bodyJson().extractingPath("$.results").isEqualTo(List.of("img-slow"));
    }

    @Test
    void createOne_201_failed_whenTheOperationFails() throws Exception {
        given(imageService.exists("img")).willReturn(true);
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "test-failing", "parameters": {"count": 1}}"""))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.status").isEqualTo("FAILED");
    }

    @Test
    void createOne_404_whenNoImage() throws Exception {
        given(imageService.exists("none")).willReturn(false);
        assertThat(mvc.post().uri("/images/none/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "test-echo", "parameters": {"count": 1}}"""))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void createOne_400_whenTypeIsMissingOrUnknown() {
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"parameters": {"count": 1}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "no-such-type"}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createOne_400_whenParametersAreInvalid() {
        // fails a constraint
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "test-echo", "parameters": {"count": 0}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors.count").isNotNull();
        // an unknown property (e.g. a typo)
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "test-echo", "parameters": {"cuont": 1}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
        // a wrong type
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "test-echo", "parameters": {"count": "many"}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createOne_400_whenThumbnailParametersAreInvalid() {
        // the built-in thumbnail's parameters are validated before anything runs (so no libvips is needed here)
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "thumbnail", "parameters": {"width": 0}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "thumbnail", "parameters": {"width": 400, "format": "image/bmp"}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                           .content("""
                                            {"type": "thumbnail", "parameters": {"width": 400, "crop": "sideways"}}"""))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    /**
     * Every built-in type is registered and accepts valid parameters: the request gets past the type and parameter
     * checks to the image check (404, as there is no image), without running anything.
     */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            """
            {"type": "thumbnail", "parameters": {"width": 400, "crop": "Attention"}}""",
            """
            {"type": "convert", "parameters": {"format": "image/webp", "quality": 80}}""",
            """
            {"type": "resize", "parameters": {"scale": 0.5, "kernel": "nearest"}}""",
            """
            {"type": "rotate", "parameters": {"angle": -90}}""",
            """
            {"type": "flip", "parameters": {"direction": "horizontal"}}""",
            """
            {"type": "crop", "parameters": {"left": 0, "top": 10, "width": 100, "height": 50}}""",
            """
            {"type": "smartcrop", "parameters": {"width": 100, "height": 100, "focus": "entropy"}}""",
            """
            {"type": "split", "parameters": {"maxHeight": 1200, "format": "image/png"}}""",
            """
            {"type": "blur", "parameters": {"sigma": 2.5}}""",
            """
            {"type": "sharpen", "parameters": {}}""",
            """
            {"type": "grayscale"}""",
            """
            {"type": "rotate", "parameters": {"angle": 30, "background": "#ffffff80", "format": "image/tiff"}}""",
            """
            {"type": "pad", "parameters": {"top": 10, "extend": "mirror"}}""",
            """
            {"type": "canvas", "parameters": {"width": 800, "height": 600, "gravity": "north_east", "background": "#000000"}}""",
            """
            {"type": "flatten", "parameters": {"background": "#00FF00", "format": "image/heif"}}""",
            """
            {"type": "trim", "parameters": {"threshold": 20}}""",
            """
            {"type": "colourspace", "parameters": {"space": "cmyk"}}""",
            """
            {"type": "icc", "parameters": {"profile": "p3", "intent": "perceptual"}}""",
            """
            {"type": "adjust", "parameters": {"brightness": 1.1, "contrast": 1.2, "saturation": 0, "hue": -30, "gamma": 0.8}}""",
            """
            {"type": "invert"}""",
            """
            {"type": "composite", "parameters": {"overlay": "logo", "gravity": "south_east", "x": -10, "y": -10, "opacity": 0.5, "mode": "multiply"}}"""
    })
    void createOne_404_builtInTypesAcceptValidParameters(final String content) throws Exception {
        given(imageService.exists("none")).willReturn(false);
        assertThat(mvc.post().uri("/images/none/operations").contentType(MediaType.APPLICATION_JSON).content(content))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            """
            {"type": "convert", "parameters": {}}""",
            """
            {"type": "convert", "parameters": {"format": "image/png", "quality": 101}}""",
            """
            {"type": "resize", "parameters": {"scale": 0}}""",
            """
            {"type": "resize", "parameters": {"scale": 9}}""",
            """
            {"type": "resize", "parameters": {"scale": 1, "kernel": "bilinear"}}""",
            """
            {"type": "rotate", "parameters": {"angle": 361}}""",
            """
            {"type": "flip", "parameters": {}}""",
            """
            {"type": "flip", "parameters": {"direction": "diagonal"}}""",
            """
            {"type": "crop", "parameters": {"left": -1, "top": 0, "width": 10, "height": 10}}""",
            """
            {"type": "crop", "parameters": {"left": 0, "top": 0, "width": 0, "height": 10}}""",
            """
            {"type": "smartcrop", "parameters": {"width": 10, "height": 0}}""",
            """
            {"type": "split", "parameters": {"maxHeight": 0}}""",
            """
            {"type": "blur", "parameters": {"sigma": 0}}""",
            """
            {"type": "blur", "parameters": {"sigma": 101}}""",
            """
            {"type": "sharpen", "parameters": {"sigma": 0.01}}""",
            """
            {"type": "grayscale", "parameters": {"format": "image/bmp"}}""",
            """
            {"type": "grayscale", "parameters": {"colour": false}}""",
            """
            {"type": "rotate", "parameters": {"angle": 30, "background": "white"}}""",
            """
            {"type": "pad", "parameters": {"top": -1}}""",
            """
            {"type": "pad", "parameters": {"extend": "black"}}""",
            """
            {"type": "canvas", "parameters": {"width": 8193, "height": 10}}""",
            """
            {"type": "canvas", "parameters": {"width": 10, "height": 10, "gravity": "middle"}}""",
            """
            {"type": "flatten", "parameters": {"background": "#fff"}}""",
            """
            {"type": "trim", "parameters": {"threshold": 256}}""",
            """
            {"type": "colourspace", "parameters": {}}""",
            """
            {"type": "colourspace", "parameters": {"space": "lab"}}""",
            """
            {"type": "icc", "parameters": {"profile": "/etc/passwd"}}""",
            """
            {"type": "adjust", "parameters": {"brightness": -1}}""",
            """
            {"type": "adjust", "parameters": {"gamma": 0}}""",
            """
            {"type": "adjust", "parameters": {"hue": 361}}""",
            """
            {"type": "composite", "parameters": {}}""",
            """
            {"type": "composite", "parameters": {"overlay": "logo", "opacity": 1.5}}""",
            """
            {"type": "composite", "parameters": {"overlay": "logo", "mode": "clear"}}"""
    })
    void createOne_400_builtInTypesRejectInvalidParameters(final String content) {
        assertThat(mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON).content(content))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void readOne_404_whenNoSuchOperationForTheImage() throws Exception {
        given(imageService.exists("img")).willReturn(true);
        final var id = JsonPath.<String>read(
                mvc.post().uri("/images/img/operations").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                         {"type": "test-echo", "parameters": {"count": 1}}""")
                        .exchange().getResponse().getContentAsString(),
                "$.id");
        assertThat(mvc.get().uri("/images/other/operations/" + id)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.get().uri("/images/img/operations/no-such-id")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ImageService imageService;
}
