package io.github.jinahya.vips.api.web.bind;

import io.github.jinahya.vips.api.stereotype.ImageService;
import io.github.jinahya.vips.api.stereotype.ImageContent;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequestMapping(path = {'/' + ImagesController.REQUEST_MAPPING_PATH})
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Slf4j
class ImagesController {

    static final String REQUEST_MAPPING_PATH = "images";

    // -----------------------------------------------------------------------------------------------------------------
    static final String PATH_NAME_ID = "id";

    static final String PATH_PATTERN_ID = ".+";

    static final String PATH_SEGMENT_ID = '{' + PATH_NAME_ID + ':' + PATH_PATTERN_ID + '}';

    // ---------------------------------------------------------------------------------------------------- CONSTRUCTORS

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Creates an image from the raw request body.
     * <p>
     * The body is taken as the request's own {@link InputStream}: no message converter runs and nothing is buffered, so
     * memory stays bounded regardless of the upload size. The stream is handed, unread, to
     * {@link ImageService#create(ImageContent)}, which reads it on this (request) thread.
     *
     * @param contentType   the value of the {@value HttpHeaders#CONTENT_TYPE} header.
     * @param contentLength the value of the {@value HttpHeaders#CONTENT_LENGTH} header; {@code null} when absent (e.g.
     *                      chunked transfer).
     * @param body          the raw request body.
     * @param uriBuilder    a builder for the location of the created image, relative to the current request.
     * @return a {@code 201 Created} response with the location of the created image.
     * @throws IOException if an I/O error occurs.
     */
    @PostMapping(consumes = {"image/*"})
    ResponseEntity<Void> createOne(
            @RequestHeader(HttpHeaders.CONTENT_TYPE) final MediaType contentType,
            @RequestHeader(value = HttpHeaders.CONTENT_LENGTH, required = false) final @Nullable Long contentLength,
            final InputStream body,
            final UriComponentsBuilder uriBuilder)
            throws IOException {
        final var id = imageService.create(new ImageContent(contentType, contentLength, body));
        return ResponseEntity.created(
                uriBuilder.path("/{path}/{id}").buildAndExpand(REQUEST_MAPPING_PATH, id).toUri()
        ).build();
    }

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Reads the image identified by the specified identifier.
     * <p>
     * The content is streamed, never aggregated: its stream is wrapped in an {@link InputStreamResource}, which
     * Spring's {@code ResourceHttpMessageConverter} copies to the response in chunks and then closes.
     *
     * @param id the identifier of the image.
     * @return a {@code 200 OK} response with the image, or {@code 404 Not Found} when no image is identified by
     * {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    @GetMapping(
            path = {
                    '/' + PATH_SEGMENT_ID
            }
    )
    ResponseEntity<InputStreamResource> readOne(@PathVariable(PATH_NAME_ID) final String id) throws IOException {
        return imageService.read(id)
                .map(content -> {
                    final var builder = ResponseEntity.ok().contentType(content.type());
                    if (content.length() != null) {
                        builder.contentLength(content.length());
                    }
                    return builder.body(new InputStreamResource(content.content()));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // -----------------------------------------------------------------------------------------------------------------

    private final ImageService imageService;
}
