# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

`io.github.jinahya:vips-api`: a single-module Maven project, a **Spring module** (not an application) built on
[vips-ffm](https://github.com/lopcode/vips-ffm) (Java FFM bindings for libvips). Base package `io.github.jinahya.vips.api`.
The project is at the design stage: `VIPS.asciidoc` holds the analysis, the target architecture, the decision log
(D1–D6) and the open questions. Read its "Project status and handover" section before doing design or code work.

## Commands

- Build and test: `mvn verify` (no Maven wrapper; needs Maven 3.9+ and JDK 25+, enforced by maven-enforcer)
- Single test: `mvn test -Dtest=VipsApiApplicationTest` (or `-Dtest=Class#method`)
- Tests that need libvips (`*IT`, failsafe): `docker compose run --rm it`. It runs `mvn -Pfailsafe verify
  -Dvips.required=true` in an Ubuntu 24.04 image with `libvips42` (`docker/it/Dockerfile`); nothing native is installed
  on the host. Sources are mounted read-only; build output and `~/.m2` live in volumes.
- Run the test host: start `VipsApiApplication` from `src/test/java` in the IDE; no Maven run goal is configured.
- Render docs: `asciidoctor VIPS.asciidoc` (it includes `VIPS-operations.asciidoc` as an appendix)
- Regenerate the operations catalogue (see the "Regenerating" section of `VIPS.asciidoc` for exact clones/commits):
  `python3 -I tools/gen_ops.py <vips-ffm>/core/src/main/java/app/photofox/vipsffm/VImage.java <libvips>/libvips VIPS-operations.asciidoc`

`VIPS-operations.asciidoc` is generated: never edit it by hand.

The parent is `io.github.jinahya:jinahya-parent` (→ `central-parent`): license, developers, scm, release and Central
publishing (its `central-*` profiles), and a `dependencyConvergence` enforcer rule. It declares the GitHub Packages
repository `https://maven.pkg.github.com/jinahya/*`; the Docker build works without credentials for it.

## Hard constraints (decisions recorded in VIPS.asciidoc)

- **D4 (lifted) / D7: the API is agreed.** Images are resources (`/images`, `/images/{id}`); processing goes through
  `POST /images/{imageId}/operations` (`{"type", "parameters"}`), which creates an operation resource (`201`, polled at
  `.../operations/{operationId}` until its `status` is terminal). New operations are `ImageOperationType<P>` beans;
  libvips-backed ones extend `stereotype.intrinsic.VipsImageOperationType` and implement `process` (see the built-in
  `*OperationType`s). Parameter records implement `OutputParameters` (`format`, `quality`) and hold no vips-ffm types.
  Parameter checks that need the image (e.g. a crop inside it) throw `IllegalArgumentException` from `process`.
  Types that need more stored images (e.g. `composite`'s overlay) override `inputs(P)` and the 4-argument `process`.
  Colours are `#RRGGBB[AA]` strings (`OutputParameters.COLOR_PATTERN`), turned into band values by `VipsImages.pixel`.
- **D5: main scope depends only on Spring Framework artifacts plus `vips-ffm-core` and `slf4j-api`** (the facade only;
  never a binding such as logback). Spring Boot is test-scope only;
  the `@SpringBootApplication` host lives in `src/test/java`. maven-enforcer fails the build otherwise.
- **D1:** use `com.lopcode.vips-ffm:vips-ffm-core`; `app.photofox.vips-ffm` (relocated old group) is banned.
- **D2:** bundle no native libraries (`io.github.ghosthack` banned). libvips comes from the runtime environment.
- D6: the web stack is Spring MVC (`spring-webmvc` in main, `spring-boot-starter-webmvc(-test)` in test) on virtual
  threads. The core (`ImageService`) is blocking and stack-neutral; request bodies are `InputStream`s. WebFlux was tried
  and reverted (see D6 in `VIPS.asciidoc`).
- `spring-framework.version` and `spring-boot.version` in `pom.xml` must be upgraded in step (Boot 4.2.1 ↔ Framework 7.1.1).
  The framework BOM is imported first so it manages main-scope Spring artifacts.
- Lombok is `provided` (compile time only) and must also be listed in the compiler plugin's `annotationProcessorPaths`
  (JDK 23+ skips class-path processor discovery). Its version is pinned by `lombok.version`, not by the Boot BOM.
- MapStruct (`mapstruct`, `provided`) is processed after Lombok: keep `annotationProcessorPaths` in the order
  lombok → lombok-mapstruct-binding → mapstruct-processor. `-Amapstruct.defaultComponentModel=spring` makes the
  generated mappers Spring beans, so no MapStruct class is needed at run time (don't use `Mappers.getMapper`).
- `jackson-databind` is Jackson **3** (`tools.jackson.core`, packages `tools.jackson.*`; annotations stay in
  `com.fasterxml.jackson.annotation`) and `provided`: the host (Spring Boot 4 always) supplies it. Keep
  `jackson.version` in step with Spring Boot's.
- OpenAPI: controllers carry `io.swagger.v3.oas.annotations` (`swagger-annotations` 3.0.0, `provided`); springdoc
  (`springdoc-openapi-starter-webmvc-ui` 3.3.1) is test scope only (a Boot starter, D5). Keep `swagger-annotations.version`
  equal to the swagger-core version springdoc uses. Swagger's `@RequestBody` clashes with Spring's: use its FQN where
  both appear. Run the test host and open `/swagger-ui.html`.
- `jakarta.validation-api` is `provided` (keeps D5): use its constraint annotations freely, but don't reference
  `jakarta.validation` types (`Validator`, etc.) in code paths that run without a provider. The test host gets
  hibernate-validator via `spring-boot-starter-validation` (test scope).

## vips-ffm facts that shape any implementation

- Every native object (`VImage`, `VSource`, `VTarget`, `VBlob`) belongs to a **confined `Arena`** opened by
  `Vips.run(arena -> ...)`. One unit of work = one `Vips.run` on one thread. Never store, cache, pass across threads,
  or return a `VImage` from a controller; only plain Java values (`byte[]`, DTOs) may leave the callback. Copy output
  out (`VBlob.getBytes()`, `asClonedByteBuffer()`) or stream it fully inside the callback.
- Native downcalls block and libvips spawns its own workers, so admission control (semaphore/bounded pool) is needed
  even with virtual threads.
- Untrusted operations (JXL, SVG, PDF, magick, etc., and HEIF load with libheif < 1.23.2) are blocked by default;
  `Vips.allowUntrustedOperations()` is all-or-nothing. The design proposes a direct FFM downcall to
  `vips_operation_block_set` for per-loader unblocking.
- Requires `--enable-native-access=ALL-UNNAMED` (already set in surefire's `argLine`). Auto-init happens on first load
  of `Vips`/`VipsHelper`/`VipsInvoker` (`-Dvipsffm.autoinit=false` disables it).
- vips-ffm is generated from libvips 8.19, but the Docker ITs (and Ubuntu 24.04) run 8.15: a `VImage` method can be
  missing at run time (e.g. `addalpha` is 8.16+; use `VipsImages.addAlpha`), and its `VipsError` has an empty message.
  Encoding keeps only the ICC profile (`keep`, 8.15+). TIFF can't be written to a stream (`tiffsaveBuffer` instead).
- Tests that touch libvips are `*IT` classes, `@EnabledIf("io.github.jinahya.vips.api.Libvips#available")` (see
  `ThumbnailOperationTypeIT`), run by failsafe in the `failsafe` profile only (the sibling projects' convention). Run them
  in Docker (above), not by installing libvips on a machine. Where libvips is missing they are skipped, unless
  `-Dvips.required=true`, which makes them fail. Keep tests that need no libvips in `*Test` classes.
- Never touch `Vips`/vips-ffm classes while beans are created (e.g. in constructors or static fields of beans): that
  loads libvips, and the context must start without it.

## Repo notes

- `.idea/codeStyles` is a git submodule (`git@github.com:onacit/dot-idea-codestyles.git`) with the IDE code style.
- When decisions change, update the Decisions table and status section in `VIPS.asciidoc`.
