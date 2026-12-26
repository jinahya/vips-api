package io.github.jinahya.vips.api.web.bind;

import io.github.jinahya.vips.api.stereotype.ImageContent;
import io.github.jinahya.vips.api.stereotype.ImageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

@SpringBootTest
@AutoConfigureMockMvc
class ImagesControllerTest {

    @Test
    void createOne_201_andServiceReadsTheBody() throws Exception {
        final var body = new byte[1024 * 1024];
        ThreadLocalRandom.current().nextBytes(body);
        final var read = new AtomicReference<byte[]>();
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            final ImageContent source = i.getArgument(0);
            assertThat(source.type()).isEqualTo(MediaType.IMAGE_PNG_VALUE); // MockMvc's appended charset is dropped
            read.set(source.content().readAllBytes());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").contentType(MediaType.IMAGE_PNG).content(body))
                .hasStatus(HttpStatus.CREATED)
                .headers().hasValue(HttpHeaders.LOCATION, "http://localhost/images/some-id");
        assertThat(read.get()).isEqualTo(body);
    }

    @Test
    void createOne_201_locationHasNoQueryString() throws Exception {
        given(imageService.create(any(ImageContent.class))).willReturn("some-id");
        assertThat(mvc.post().uri("/images?foo=bar").contentType(MediaType.IMAGE_JPEG).content(new byte[1]))
                .hasStatus(HttpStatus.CREATED)
                .headers().hasValue(HttpHeaders.LOCATION, "http://localhost/images/some-id");
    }

    @Test
    void createOne_multipart_201_andServiceReadsThePart() throws Exception {
        final var bytes = new byte[1024 * 1024];
        ThreadLocalRandom.current().nextBytes(bytes);
        final var read = new AtomicReference<byte[]>();
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            final ImageContent content = i.getArgument(0);
            assertThat(content.type()).isEqualTo(MediaType.IMAGE_PNG_VALUE);
            assertThat(content.length()).isEqualTo(bytes.length);
            read.set(content.content().readAllBytes());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile(ImagesController.PART_NAME_IMAGE, "a.png", "image/png", bytes)))
                .hasStatus(HttpStatus.CREATED)
                .headers().hasValue(HttpHeaders.LOCATION, "http://localhost/images/some-id");
        assertThat(read.get()).isEqualTo(bytes);
    }

    @Test
    void createOne_multipart_400_whenNoFileChosen() {
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile(ImagesController.PART_NAME_IMAGE, "",
                                                       MediaType.APPLICATION_OCTET_STREAM_VALUE, new byte[0])))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createOne_multipart_400_whenPartIsMissing() {
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile("other", "a.png", "image/png", new byte[1])))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createOne_multipart_415_whenPartIsNotAnImage() {
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile(ImagesController.PART_NAME_IMAGE, "a.txt", "text/plain",
                                                       new byte[1])))
                .hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void createOne_multipart_415_whenPartTypeIsMalformed() {
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile(ImagesController.PART_NAME_IMAGE, "a.png", "not a type",
                                                       new byte[1])))
                .hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void createOne_201_typeIsUnknown_whenOctetStream() throws Exception {
        final var type = new AtomicReference<String>("unset");
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            type.set(i.<ImageContent>getArgument(0).type());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").contentType(MediaType.APPLICATION_OCTET_STREAM).content(new byte[1]))
                .hasStatus(HttpStatus.CREATED);
        assertThat(type.get()).isNull();
    }

    @Test
    void createOne_201_typeIsUnknown_whenNoContentType() throws Exception {
        final var type = new AtomicReference<String>("unset");
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            type.set(i.<ImageContent>getArgument(0).type());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").content(new byte[1]))
                .hasStatus(HttpStatus.CREATED);
        assertThat(type.get()).isNull();
    }

    @Test
    void createOne_multipart_201_typeIsUnknown_whenPartIsOctetStream() throws Exception {
        final var type = new AtomicReference<String>("unset");
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            type.set(i.<ImageContent>getArgument(0).type());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile(ImagesController.PART_NAME_IMAGE, "a.heic",
                                                       MediaType.APPLICATION_OCTET_STREAM_VALUE, new byte[1])))
                .hasStatus(HttpStatus.CREATED);
        assertThat(type.get()).isNull();
    }

    @Test
    void createOne_400_whenContentLengthIsZero() {
        assertThat(mvc.post().uri("/images").contentType(MediaType.IMAGE_JPEG)
                           .header(HttpHeaders.CONTENT_LENGTH, "0").content(new byte[0]))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createOne_415_whenContentTypeIsNotAnImage() {
        assertThat(mvc.post().uri("/images").contentType(MediaType.TEXT_PLAIN).content("x"))
                .hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void readOne_200_streamsTheContent_andClosesTheStream() throws Exception {
        final var bytes = new byte[1024 * 1024];
        ThreadLocalRandom.current().nextBytes(bytes);
        final var closed = new AtomicBoolean();
        final var stream = new ByteArrayInputStream(bytes) {
            @Override
            public void close() {
                closed.set(true);
            }
        };
        given(imageService.read("some.id"))
                .willReturn(
                        Optional.of(new ImageContent(MediaType.IMAGE_PNG_VALUE, (long) bytes.length, null, stream)));
        assertThat(mvc.get().uri("/images/some.id"))
                .hasStatusOk()
                .hasContentType(MediaType.IMAGE_PNG)
                .hasHeader(HttpHeaders.CONTENT_LENGTH, String.valueOf(bytes.length))
                .hasHeader("X-Content-Type-Options", "nosniff")
                .body().isEqualTo(bytes);
        assertThat(closed).isTrue();
    }

    @Test
    void readOne_200_octetStream_whenServiceReturnsNoType() throws Exception {
        given(imageService.read("some.id"))
                .willReturn(Optional.of(new ImageContent(null, null, null, new ByteArrayInputStream(new byte[1]))));
        assertThat(mvc.get().uri("/images/some.id"))
                .hasStatusOk()
                .hasContentType(MediaType.APPLICATION_OCTET_STREAM)
                .hasHeader("X-Content-Type-Options", "nosniff");
    }

    @Test
    void createOne_filename_fromContentDisposition() throws Exception {
        final var filename = new AtomicReference<String>("unset");
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            filename.set(i.<ImageContent>getArgument(0).filename());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").contentType(MediaType.IMAGE_PNG)
                           .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"../a.png\"")
                           .content(new byte[1]))
                .hasStatus(HttpStatus.CREATED);
        assertThat(filename.get()).isEqualTo("a.png");
    }

    @Test
    void createOne_filename_nullWhenContentDispositionIsAbsentOrMalformed() throws Exception {
        final var filename = new AtomicReference<String>("unset");
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            filename.set(i.<ImageContent>getArgument(0).filename());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").contentType(MediaType.IMAGE_PNG).content(new byte[1]))
                .hasStatus(HttpStatus.CREATED);
        assertThat(filename.get()).isNull();
        filename.set("unset");
        assertThat(mvc.post().uri("/images").contentType(MediaType.IMAGE_PNG)
                           .header(HttpHeaders.CONTENT_DISPOSITION, "; filename=\"unterminated")
                           .content(new byte[1]))
                .hasStatus(HttpStatus.CREATED);
        assertThat(filename.get()).isNull();
    }

    @Test
    void createOne_multipart_filename_isReducedToABaseName() throws Exception {
        final var filename = new AtomicReference<String>("unset");
        given(imageService.create(any(ImageContent.class))).willAnswer(i -> {
            filename.set(i.<ImageContent>getArgument(0).filename());
            return "some-id";
        });
        assertThat(mvc.post().uri("/images").multipart()
                           .file(new MockMultipartFile(ImagesController.PART_NAME_IMAGE, "C:\\Users\\me\\IMG_0042.HEIC",
                                                       MediaType.APPLICATION_OCTET_STREAM_VALUE, new byte[1])))
                .hasStatus(HttpStatus.CREATED);
        assertThat(filename.get()).isEqualTo("IMG_0042.HEIC");
    }

    @Test
    void readOne_contentDisposition_whenFilenameIsStored() throws Exception {
        given(imageService.read("some.id")).willReturn(Optional.of(
                new ImageContent(MediaType.IMAGE_JPEG_VALUE, 1L, "사진 1.jpg", new ByteArrayInputStream(new byte[1]))));
        assertThat(mvc.get().uri("/images/some.id"))
                .hasStatusOk()
                .headers().hasHeaderSatisfying(HttpHeaders.CONTENT_DISPOSITION, values -> {
                    final var disposition = ContentDisposition.parse(values.getFirst());
                    assertThat(disposition.isInline()).isTrue();
                    assertThat(disposition.getFilename()).isEqualTo("사진 1.jpg");
                });
    }

    @Test
    void filename_reducesToABaseName() {
        assertThat(ImagesController.filename(null)).isNull();
        assertThat(ImagesController.filename("a.png")).isEqualTo("a.png");
        assertThat(ImagesController.filename("../../etc/passwd")).isEqualTo("passwd");
        assertThat(ImagesController.filename("C:\\x\\a.png")).isEqualTo("a.png");
        assertThat(ImagesController.filename("a\u0000b\n.png")).isEqualTo("ab.png");
        assertThat(ImagesController.filename("dir/")).isNull();
        assertThat(ImagesController.filename("..")).isNull();
        assertThat(ImagesController.filename("   ")).isNull();
    }

    @Test
    void readOne_404_whenNotFound() throws Exception {
        given(imageService.read("none")).willReturn(Optional.empty());
        assertThat(mvc.get().uri("/images/none"))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void updateOne_204_andServiceReadsTheBody() throws Exception {
        final var body = new byte[1024 * 1024];
        ThreadLocalRandom.current().nextBytes(body);
        final var read = new AtomicReference<byte[]>();
        given(imageService.update(eq("some.id"), any(ImageContent.class))).willAnswer(i -> {
            final ImageContent content = i.getArgument(1);
            assertThat(content.type()).isEqualTo(MediaType.IMAGE_JPEG_VALUE);
            read.set(content.content().readAllBytes());
            return true;
        });
        assertThat(mvc.put().uri("/images/some.id").contentType(MediaType.IMAGE_JPEG).content(body))
                .hasStatus(HttpStatus.NO_CONTENT);
        assertThat(read.get()).isEqualTo(body);
    }

    @Test
    void updateOne_404_whenNotFound() throws Exception {
        given(imageService.update(eq("none"), any(ImageContent.class))).willReturn(false);
        assertThat(mvc.put().uri("/images/none").contentType(MediaType.IMAGE_JPEG).content(new byte[1]))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void updateOne_400_whenContentLengthIsZero() {
        assertThat(mvc.put().uri("/images/some.id").contentType(MediaType.IMAGE_JPEG)
                           .header(HttpHeaders.CONTENT_LENGTH, "0").content(new byte[0]))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void updateOne_204_typeIsUnknown_whenOctetStream() throws Exception {
        final var type = new AtomicReference<String>("unset");
        given(imageService.update(eq("some.id"), any(ImageContent.class))).willAnswer(i -> {
            type.set(i.<ImageContent>getArgument(1).type());
            return true;
        });
        assertThat(
                mvc.put().uri("/images/some.id").contentType(MediaType.APPLICATION_OCTET_STREAM).content(new byte[1]))
                .hasStatus(HttpStatus.NO_CONTENT);
        assertThat(type.get()).isNull();
    }

    @Test
    void updateOne_415_whenContentTypeIsNotAnImage() {
        assertThat(mvc.put().uri("/images/some.id").contentType(MediaType.TEXT_PLAIN).content("x"))
                .hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void deleteOne_204() throws Exception {
        given(imageService.delete("some.id")).willReturn(true);
        assertThat(mvc.delete().uri("/images/some.id"))
                .hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void deleteOne_204_whenNotFound() throws Exception {
        given(imageService.delete("none")).willReturn(false);
        assertThat(mvc.delete().uri("/images/none"))
                .hasStatus(HttpStatus.NO_CONTENT);
    }

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ImageService imageService;
}
