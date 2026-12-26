package io.github.jinahya.vips.api.web.bind;

import io.github.jinahya.vips.api.stereotype.ImageOperation;
import io.github.jinahya.vips.api.stereotype.ImageOperationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.LinkedHashMap;

/**
 * Operations on an image: {@code POST /images/{imageId}/operations} creates one, {@code GET .../{operationId}} reads
 * it.
 * <p>
 * An operation is a resource from the moment it is created ({@code 201 Created}); its operation type decides whether it
 * completes while being created or later, so clients read its {@code status} either way and poll its location until the
 * status is terminal.
 */
@Tag(name = "image operations",
     description = "Operations on an image (e.g. `thumbnail`). Each creates an operation resource; poll it until its "
                   + "`status` is `SUCCEEDED` or `FAILED`, then use its `results` (the ids of the new images).")
@RestController
@RequestMapping(path = {'/' + ImageOperationsController.REQUEST_MAPPING_PATH})
@Slf4j
class ImageOperationsController {

    static final String REQUEST_MAPPING_PATH =
            ImagesController.REQUEST_MAPPING_PATH + '/' + ImagesController.PATH_SEGMENT_IMAGE_ID + "/operations";

    // -----------------------------------------------------------------------------------------------------------------
    static final String PATH_NAME_OPERATION_ID = "operationId";

    static final String PATH_PATTERN_OPERATION_ID = ".+";

    static final String PATH_SEGMENT_OPERATION_ID =
            '{' + PATH_NAME_OPERATION_ID + ':' + PATH_PATTERN_OPERATION_ID + '}';

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * The seconds a client should wait before polling an operation that is not complete yet.
     */
    static final String RETRY_AFTER_SECONDS = "1";

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * A request to create an operation, e.g.
     * {@code {"type": "thumbnail", "parameters": {"width": 400, "format": "image/webp"}}}.
     *
     * @param type       the name of the operation type.
     * @param parameters the parameters, bound to the type's parameters type; {@code null} for none.
     */
    record Request(@Nullable String type, @Nullable JsonNode parameters) {

    }

    private static ResponseEntity<ProblemDetail> badRequest(final String detail) {
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail));
    }

    // ---------------------------------------------------------------------------------------------------- CONSTRUCTORS
    ImageOperationsController(final ImageOperationService imageOperationService,
                              final ObjectProvider<ObjectMapper> objectMapper,
                              final ObjectProvider<Validator> validator) {
        super();
        this.imageOperationService = imageOperationService;
        // the host's mapper (if any), stricter for parameters: unknown properties (e.g. a typo) are errors, and enum
        // constants are case-insensitive ("down" for DOWN)
        this.parametersMapper = objectMapper.getIfAvailable(JsonMapper::shared).rebuild()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
                .build();
        // absent when the host has no bean validation provider; parameters are then not validated
        this.validator = validator.orderedStream().findFirst().orElse(null);
    }

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * Creates an operation on the image identified by the specified identifier.
     *
     * @param imageId the identifier of the image.
     * @param request the request.
     * @return a {@code 201 Created} response whose body is the created operation, located (and content-located) at
     *         {@code .../operations/{operationId}}; {@code 400 Bad Request} for a missing or unknown type, or for
     *         invalid parameters; {@code 404 Not Found} when no image is identified by {@code imageId}.
     * @throws IOException if an I/O error occurs.
     */
    @Operation(
            summary = "Create an operation on an image",
            description = """
                    `type` names the operation type; `parameters` depend on it. Every built-in type also takes \
                    `format` (`image/jpeg`, `image/png`, `image/webp`, `image/avif`, `image/gif`; default: the \
                    source's when supported, else `image/jpeg`) and `quality` (1..100, lossy formats only). Results \
                    are rotated upright and stripped of metadata. Enum values are case-insensitive; unknown \
                    parameters are errors.

                    | type | parameters | results |
                    |---|---|---|
                    | `thumbnail` | `width` (1..8192, required), `height` (1..8192), `size` (`up`, `down`*, `both`, \
                    `force`), `crop` (`none`*, `centre`, `entropy`, `attention`, `low`, `high`, `all`) | 1 |
                    | `convert` | `format` (required) | 1 |
                    | `resize` | `scale` (0..8, required), `vscale` (0..8), `kernel` (`nearest`, `linear`, `cubic`, \
                    `mitchell`, `lanczos2`, `lanczos3`*) | 1 |
                    | `rotate` | `angle` (degrees clockwise, -360..360, required) | 1 |
                    | `flip` | `direction` (`horizontal`, `vertical`; required) | 1 |
                    | `crop` | `left`, `top` (0..), `width`, `height` (1..); all required, inside the image | 1 |
                    | `smartcrop` | `width`, `height` (required, inside the image), `focus` (`centre`, `entropy`, \
                    `attention`*, `low`, `high`) | 1 |
                    | `split` | `maxHeight` (1.., required); asynchronous | 1..100, top to bottom |
                    | `blur` | `sigma` (0..100, required) | 1 |
                    | `sharpen` | `sigma` (0.1..10) | 1 |
                    | `grayscale` | none | 1 |

                    (* default) The type decides whether the operation completes before the response (synchronous) \
                    or later (asynchronous). Parameters that don't fit the image (e.g. a crop outside it) are \
                    found while processing: the operation is created and ends `FAILED`.""",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = Request.class),
                            examples = {
                                    @ExampleObject(name = "thumbnail", value = """
                                            {"type": "thumbnail",
                                             "parameters": {"width": 400, "height": 300, "crop": "attention",
                                                            "format": "image/webp", "quality": 80}}"""),
                                    @ExampleObject(name = "convert", value = """
                                            {"type": "convert", "parameters": {"format": "image/webp"}}"""),
                                    @ExampleObject(name = "split", value = """
                                            {"type": "split", "parameters": {"maxHeight": 1200}}""")
                            }
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Created; the body is the operation's state.",
                                 content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                                    schema = @Schema(implementation = ImageOperation.class)),
                                 headers = {
                                         @Header(name = HttpHeaders.LOCATION,
                                                 description = "The location of the operation."),
                                         @Header(name = HttpHeaders.CONTENT_LOCATION,
                                                 description = "Same as `Location`: the body represents it.")
                                 }),
                    @ApiResponse(responseCode = "400", description = "Missing or unknown type, or invalid parameters.",
                                 content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "No such image.", content = @Content)
            }
    )
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE})
    ResponseEntity<?> createOne(@Parameter(description = "The identifier of the image.")
                                @PathVariable(ImagesController.PATH_NAME_IMAGE_ID) final String imageId,
                                @RequestBody final Request request)
            throws IOException {
        final var typeName = request.type();
        if (typeName == null || typeName.isBlank()) {
            return badRequest("'type' is required");
        }
        final var type = imageOperationService.findType(typeName).orElse(null);
        if (type == null) {
            return badRequest("unknown operation type: '" + typeName + "'");
        }
        final Object parameters;
        try {
            final var node = request.parameters();
            parameters = parametersMapper.treeToValue(
                    node == null || node.isNull() ? parametersMapper.createObjectNode() : node,
                    type.parametersType());
        } catch (final JacksonException je) {
            return badRequest("invalid parameters: " + je.getOriginalMessage());
        }
        if (validator != null) {
            final var errors = validator.validateObject(parameters);
            if (errors.hasErrors()) {
                final var fields = new LinkedHashMap<String, @Nullable String>();
                errors.getFieldErrors().forEach(fe -> fields.put(fe.getField(), fe.getDefaultMessage()));
                final var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "invalid parameters");
                problem.setProperty("errors", fields);
                return ResponseEntity.badRequest().body(problem);
            }
        }
        return imageOperationService.create(imageId, type.name(), parameters)
                .<ResponseEntity<?>>map(operation -> {
                    final var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                            .path("/{operationId}").buildAndExpand(operation.id())
                            .toUri();
                    return ResponseEntity.created(location)
                            .header(HttpHeaders.CONTENT_LOCATION, location.toString())
                            .body(operation);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Reads the specified operation of the specified image.
     *
     * @param imageId     the identifier of the image.
     * @param operationId the identifier of the operation.
     * @return a {@code 200 OK} response whose body is the operation, with {@code Retry-After} while its status is not
     *         terminal; {@code 404 Not Found} when no such operation exists for the image.
     */
    @Operation(
            summary = "Read an operation",
            responses = {
                    @ApiResponse(responseCode = "200", description = "The operation's current state.",
                                 useReturnTypeSchema = true,
                                 headers = @Header(name = HttpHeaders.RETRY_AFTER,
                                                   description = "Seconds to wait before polling again; only while "
                                                                 + "the status is not terminal.")),
                    @ApiResponse(responseCode = "404", description = "No such operation for the image.",
                                 content = @Content)
            }
    )
    @GetMapping(path = {'/' + PATH_SEGMENT_OPERATION_ID})
    ResponseEntity<ImageOperation> readOne(@Parameter(description = "The identifier of the image.")
                                           @PathVariable(ImagesController.PATH_NAME_IMAGE_ID) final String imageId,
                                           @Parameter(description = "The identifier of the operation.")
                                           @PathVariable(PATH_NAME_OPERATION_ID) final String operationId) {
        return imageOperationService.read(imageId, operationId)
                .map(operation -> {
                    final var builder = ResponseEntity.ok();
                    if (!operation.status().isTerminal()) {
                        builder.header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS);
                    }
                    return builder.body(operation);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // -----------------------------------------------------------------------------------------------------------------
    private final ImageOperationService imageOperationService;

    private final ObjectMapper parametersMapper;

    private final @Nullable Validator validator;
}
