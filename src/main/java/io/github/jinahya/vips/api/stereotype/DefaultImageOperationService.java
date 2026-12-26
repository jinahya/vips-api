package io.github.jinahya.vips.api.stereotype;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The default {@link ImageOperationService}: operation types are the {@link ImageOperationType} beans, operations are
 * kept in memory, and asynchronous operations run on virtual threads.
 * <p>
 * Operations are lost on restart and never evicted; a persistent store (and retention) is left to later work.
 */
@Service
@Slf4j
class DefaultImageOperationService
        implements ImageOperationService, AutoCloseable {

    DefaultImageOperationService(final List<ImageOperationType<?>> types, final ImageService imageService) {
        super();
        this.types = types.stream().collect(Collectors.toUnmodifiableMap(
                ImageOperationType::name, Function.identity(),
                (t1, t2) -> {
                    throw new IllegalStateException(
                            "duplicate operation type name '" + t1.name() + "': " + t1 + ", " + t2);
                }));
        this.imageService = imageService;
    }

    @Override
    public void close() {
        executor.close(); // waits for running operations
    }

    // -----------------------------------------------------------------------------------------------------------------
    @Override
    public Optional<ImageOperationType<?>> findType(final String name) {
        return Optional.ofNullable(types.get(name));
    }

    @Override
    public Optional<ImageOperation> create(final String imageId, final String type, final Object parameters)
            throws IOException {
        final var operationType = findType(type).orElseThrow(
                () -> new NoSuchElementException("no operation type named '" + type + "'"));
        if (!imageService.exists(imageId)) {
            return Optional.empty();
        }
        final var operation = ImageOperation.pending(
                UUID.randomUUID().toString(), imageId, operationType.name(), parameters, Instant.now());
        operations.put(operation.id(), operation);
        if (operationType.asynchronous()) {
            executor.execute(() -> apply(operation, operationType));
        } else {
            apply(operation, operationType);
        }
        return Optional.of(operations.get(operation.id()));
    }

    @Override
    public Optional<ImageOperation> read(final String imageId, final String operationId) {
        return Optional.ofNullable(operations.get(operationId))
                .filter(o -> o.imageId().equals(imageId));
    }

    // -----------------------------------------------------------------------------------------------------------------
    private <P> void apply(final ImageOperation operation, final ImageOperationType<P> type) {
        final var id = operation.id();
        operations.computeIfPresent(id, (k, o) -> o.running());
        try {
            final var results = type.apply(operation.imageId(), type.parametersType().cast(operation.parameters()));
            operations.computeIfPresent(id, (k, o) -> o.succeeded(results, Instant.now()));
        } catch (final Exception e) {
            log.warn("operation failed; id: {}, type: {}", id, type.name(), e);
            final var error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            operations.computeIfPresent(id, (k, o) -> o.failed(error, Instant.now()));
        }
    }

    // -----------------------------------------------------------------------------------------------------------------
    private final Map<String, ImageOperationType<?>> types;

    private final ImageService imageService;

    private final Map<String, ImageOperation> operations = new ConcurrentHashMap<>();

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
}
