package io.github.jinahya.vips.api.web.bind;

import io.github.jinahya.vips.api.stereotype.ImageContent;
import io.github.jinahya.vips.api.stereotype.ImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

@Tag(name = "images", description = "Images: create (raw body or HTML form), read, replace, delete.")
@RestController
@RequestMapping(path = {'/' + ImagesController.REQUEST_MAPPING_PATH})
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Slf4j
class ImagesController {

    static final String REQUEST_MAPPING_PATH = "images";

    // -----------------------------------------------------------------------------------------------------------------
    static final String PATH_NAME_IMAGE_ID = "id";

    static final String PATH_PATTERN_IMAGE_ID = ".+";

    static final String PATH_SEGMENT_IMAGE_ID = '{' + PATH_NAME_IMAGE_ID + ':' + PATH_PATTERN_IMAGE_ID + '}';

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * The name of the {@code multipart/form-data} part that carries the image, e.g.
     * {@code <input type="file" name="image">}.
     */
    static final String PART_NAME_IMAGE = "image";

    // -----------------------------------------------------------------------------------------------------------------

    private static final MediaType IMAGE = new MediaType("image");

    /**
     * Reduces the specified client-supplied file name to a safe base name: directories (either separator) and control
     * characters are removed.
     *
     * @param value the file name; may be {@code null}.
     * @return the base name; {@code null} when {@code value} is {@code null} or nothing is left of it.
     */
    static @Nullable String filename(final @Nullable String value) {
        if (value == null) {
            return null;
        }
        final var base = value.substring(Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\')) + 1)
                .codePoints()
                .filter(c -> !Character.isISOControl(c))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString()
                .strip();
        return base.isEmpty() || base.equals(".") || base.equals("..") ? null : base;
    }

    /**
     * Returns the file name of the specified {@value HttpHeaders#CONTENT_DISPOSITION} header value, reduced by
     * {@link #filename(String)}.
     *
     * @param value the header value; may be {@code null}.
     * @return the file name; {@code null} when {@code value} is {@code null}, malformed, or names no file.
     */
    private static @Nullable String filenameOfContentDisposition(final @Nullable String value) {
        if (value == null) {
            return null;
        }
        try {
            return filename(ContentDisposition.parse(value).getFilename());
        } catch (final IllegalArgumentException iae) {
            return null; // lenient: the name is only a nicety
        }
    }

    private static boolean unknown(final @Nullable MediaType declared) {
        return declared == null || MediaType.APPLICATION_OCTET_STREAM.equalsTypeAndSubtype(declared);
    }

    /**
     * Returns the specified declared media type as a hint for {@link ImageContent#type()}.
     *
     * @param declared the declared media type; may be {@code null}.
     * @return {@code null} (unknown) when {@code declared} is {@code null} or {@code application/octet-stream};
     *         {@code declared}'s {@code type/subtype}, without parameters, otherwise.
     */
    private static @Nullable String hint(final @Nullable MediaType declared) {
        if (unknown(declared)) {
            return null;
        }
        return declared.getType() + '/' + declared.getSubtype(); // parameters (e.g. charset) dropped
    }

    /**
     * Returns the specified stored type as a media type for a response.
     *
     * @param type the stored type; may be {@code null}.
     * @return the media type; {@code application/octet-stream} when {@code type} is {@code null} or malformed.
     */
    private static MediaType mediaType(final @Nullable String type) {
        if (type == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(type);
        } catch (final InvalidMediaTypeException imte) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    /**
     * Returns the location of the image identified by the specified identifier: the current request's URI, without its
     * query string, followed by {@code /{id}}. Callable only on the request thread.
     *
     * @param id the identifier of the image.
     * @return the location of the image.
     */
    private static URI location(final String id) {
        // the regex of PATH_SEGMENT_IMAGE_ID ({id:.+}) is ignored on expand
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path('/' + PATH_SEGMENT_IMAGE_ID).buildAndExpand(id)
                .toUri();
    }

    // ---------------------------------------------------------------------------------------------------- CONSTRUCTORS

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Creates an image from the raw request body.
     * <p>
     * The body is taken as the request's own {@link InputStream}: no message converter runs and nothing is buffered, so
     * memory stays bounded regardless of the upload size. The stream is handed, unread, to
     * {@link ImageService#create(ImageContent)}, which reads it on this (request) thread.
     * <p>
     * The declared type is only a hint: clients that don't know the type may send {@code application/octet-stream} or
     * no {@value HttpHeaders#CONTENT_TYPE} at all, and the service detects the actual type.
     *
     * @param contentType        the value of the {@value HttpHeaders#CONTENT_TYPE} header; {@code null} when absent.
     * @param contentLength      the value of the {@value HttpHeaders#CONTENT_LENGTH} header; {@code null} when absent
     *                           (e.g. chunked transfer).
     * @param contentDisposition the value of the {@value HttpHeaders#CONTENT_DISPOSITION} header, whose
     *                           {@code filename} (if any) names the image, e.g. {@code attachment; filename="a.png"};
     *                           {@code null} when absent.
     * @param body               the raw request body.
     * @return a {@code 201 Created} response with the location of the created image.
     * @throws IOException if an I/O error occurs.
     */
    @Operation(
            summary = "Create an image",
            description = """
                    From the raw request body (streamed), or from an HTML form upload (`multipart/form-data`, part                     `image`). The declared type is only a hint: send `application/octet-stream` (or no                     `Content-Type`) when unknown.""",
            requestBody = @RequestBody(
                    required = true,
                    content = {
                            @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary")),
                            @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                                     schema = @Schema(type = "string", format = "binary"))
                    }
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Created.",
                                 headers = @Header(name = HttpHeaders.LOCATION,
                                                   description = "The location of the created image.")),
                    @ApiResponse(responseCode = "400", description = "Empty (`Content-Length: 0`, or an empty part).",
                                 content = @Content),
                    @ApiResponse(responseCode = "415", description = "Not an image type.", content = @Content)
            }
    )
    @PostMapping(consumes = {"image/*", MediaType.APPLICATION_OCTET_STREAM_VALUE})
    // also matches no Content-Type
    ResponseEntity<Void> createOne(
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) final @Nullable MediaType contentType,
            @Parameter(hidden = true)
            @Positive
            @RequestHeader(value = HttpHeaders.CONTENT_LENGTH, required = false) final @Nullable Long contentLength,
            @Parameter(description = "Optional; its `filename` names the image, e.g. `attachment; filename=\"a.png\"`.")
            @RequestHeader(value = HttpHeaders.CONTENT_DISPOSITION, required = false)
            final @Nullable String contentDisposition,
            @Parameter(hidden = true) final InputStream body)
            throws IOException {
        final var id = imageService.create(new ImageContent(
                hint(contentType), contentLength, filenameOfContentDisposition(contentDisposition), body));
        return ResponseEntity.created(location(id)).build();
    }

    /**
     * Creates an image from an HTML form upload ({@code multipart/form-data}), e.g. from
     * {@code <form method="post" enctype="multipart/form-data"><input type="file" name="image"></form>}.
     * <p>
     * The servlet container parses the request, keeping small parts in memory and writing larger ones to a temporary
     * file (the host's {@code spring.servlet.multipart.*} settings decide the threshold and the size limits), so the
     * part is read from memory or disk, not held on the heap as a whole.
     * <p>
     * The part's type is only a hint: browsers derive it from the file's extension and send
     * {@code application/octet-stream} for extensions they don't know (e.g. {@code .heic} on some systems).
     *
     * @param image the {@value #PART_NAME_IMAGE} part.
     * @return a {@code 201 Created} response with the location of the created image; {@code 400 Bad Request} when the
     *         part is empty; {@code 415 Unsupported Media Type} when the part's type is malformed, or neither an image
     *         type nor {@code application/octet-stream}.
     * @throws IOException if an I/O error occurs.
     */
    @Operation(summary = "Create an image")
    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    ResponseEntity<Void> createOne(
            @Parameter(description = "The image file, e.g. from `<input type=\"file\" name=\"image\">`.")
            @RequestPart(PART_NAME_IMAGE) final MultipartFile image)
            throws IOException {
        if (image.isEmpty()) { // e.g. a form submitted with no file chosen (browsers send an empty octet-stream part)
            return ResponseEntity.badRequest().build();
        }
        final @Nullable MediaType declared;
        try {
            final var value = image.getContentType();
            declared = value == null ? null : MediaType.parseMediaType(value);
        } catch (final InvalidMediaTypeException imte) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
        }
        if (!unknown(declared) && !IMAGE.includes(declared)) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
        }
        try (var stream = image.getInputStream()) {
            final var id = imageService.create(new ImageContent(
                    hint(declared), image.getSize(), filename(image.getOriginalFilename()), stream));
            return ResponseEntity.created(location(id)).build();
        }
    }

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Reads the image identified by the specified identifier.
     * <p>
     * The content is streamed, never aggregated: its stream is wrapped in an {@link InputStreamResource}, which
     * Spring's {@code ResourceHttpMessageConverter} copies to the response in chunks and then closes.
     * <p>
     * The response carries {@code X-Content-Type-Options: nosniff}, so browsers never second-guess the stored type.
     * Should the service return no (or a malformed) type, despite its contract, {@code application/octet-stream} is
     * sent. A stored file name is sent as {@code Content-Disposition: inline; filename=...}, so a saved download keeps
     * its name.
     *
     * @param id the identifier of the image.
     * @return a {@code 200 OK} response with the image, or {@code 404 Not Found} when no image is identified by
     *         {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    @Operation(
            summary = "Read an image",
            responses = {
                    @ApiResponse(responseCode = "200", description = "The image, in its stored type.",
                                 content = @Content(mediaType = "image/*",
                                                    schema = @Schema(type = "string", format = "binary")),
                                 headers = {
                                         @Header(name = HttpHeaders.CONTENT_DISPOSITION,
                                                 description = "`inline; filename=...` when a file name is stored."),
                                         @Header(name = "X-Content-Type-Options", description = "`nosniff`.")
                                 }),
                    @ApiResponse(responseCode = "404", description = "No such image.", content = @Content)
            }
    )
    @GetMapping(
            path = {
                    '/' + PATH_SEGMENT_IMAGE_ID
            }
    )
    ResponseEntity<InputStreamResource> readOne(
            @Parameter(description = "The identifier of the image.")
            @PathVariable(PATH_NAME_IMAGE_ID) final String id)
            throws IOException {
        return imageService.read(id)
                .map(content -> {
                    final var builder = ResponseEntity.ok()
                            .header("X-Content-Type-Options", "nosniff")
                            .contentType(mediaType(content.type()));
                    if (content.length() != null) {
                        builder.contentLength(content.length());
                    }
                    if (content.filename() != null) {
                        builder.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                                .filename(content.filename(), StandardCharsets.UTF_8)
                                .build().toString());
                    }
                    return builder.body(new InputStreamResource(content.content()));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Replaces the content of the image identified by the specified identifier with the raw request body.
     * <p>
     * The body is streamed, and its declared type is only a hint, as in {@code createOne}.
     *
     * @param id                 the identifier of the image.
     * @param contentType        the value of the {@value HttpHeaders#CONTENT_TYPE} header; {@code null} when absent.
     * @param contentLength      the value of the {@value HttpHeaders#CONTENT_LENGTH} header; {@code null} when absent
     *                           (e.g. chunked transfer).
     * @param contentDisposition the value of the {@value HttpHeaders#CONTENT_DISPOSITION} header, whose
     *                           {@code filename} (if any) names the image; {@code null} when absent.
     * @param body               the raw request body.
     * @return a {@code 204 No Content} response, or {@code 404 Not Found} when no image is identified by {@code id}.
     * @throws IOException if an I/O error occurs.
     */
    @Operation(
            summary = "Replace an image",
            description = "With the raw request body (streamed); the declared type is only a hint, as for creation.",
            requestBody = @RequestBody(
                    required = true,
                    content = {
                            @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary")),
                            @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                                     schema = @Schema(type = "string", format = "binary"))
                    }
            ),
            responses = {
                    @ApiResponse(responseCode = "204", description = "Replaced."),
                    @ApiResponse(responseCode = "400", description = "Empty (`Content-Length: 0`).",
                                 content = @Content),
                    @ApiResponse(responseCode = "404", description = "No such image.", content = @Content),
                    @ApiResponse(responseCode = "415", description = "Not an image type.", content = @Content)
            }
    )
    @PutMapping(
            path = {
                    '/' + PATH_SEGMENT_IMAGE_ID
            },
            consumes = {
                    "image/*",
                    MediaType.APPLICATION_OCTET_STREAM_VALUE // also matches no Content-Type
            }
    )
    ResponseEntity<Void> updateOne(
            @Parameter(description = "The identifier of the image.")
            @PathVariable(PATH_NAME_IMAGE_ID) final String id,
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) final @Nullable MediaType contentType,
            @Parameter(hidden = true)
            @Positive
            @RequestHeader(value = HttpHeaders.CONTENT_LENGTH, required = false) final @Nullable Long contentLength,
            @Parameter(description = "Optional; its `filename` names the image.")
            @RequestHeader(value = HttpHeaders.CONTENT_DISPOSITION, required = false)
            final @Nullable String contentDisposition,
            @Parameter(hidden = true) final InputStream body)
            throws IOException {
        final var updated = imageService.update(id, new ImageContent(
                hint(contentType), contentLength, filenameOfContentDisposition(contentDisposition), body));
        return updated ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Deletes the image identified by the specified identifier.
     * <p>
     * {@code DELETE} is idempotent: the result is "no such image" either way, so this method answers
     * {@code 204 No Content} whether or not the image existed.
     *
     * @param id the identifier of the image.
     * @return a {@code 204 No Content} response.
     * @throws IOException if an I/O error occurs.
     */
    @Operation(
            summary = "Delete an image",
            description = "Idempotent: `204` whether or not the image existed.",
            responses = @ApiResponse(responseCode = "204", description = "Deleted, or there was no such image.")
    )
    @DeleteMapping(
            path = {
                    '/' + PATH_SEGMENT_IMAGE_ID
            }
    )
    ResponseEntity<Void> deleteOne(
            @Parameter(description = "The identifier of the image.")
            @PathVariable(PATH_NAME_IMAGE_ID) final String id)
            throws IOException {
        if (!imageService.delete(id)) {
            log.debug("no image to delete; id: {}", id);
        }
        return ResponseEntity.noContent().build();
    }

    // -----------------------------------------------------------------------------------------------------------------
    private final ImageService imageService;
}
