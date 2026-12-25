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
- Run the test host: start `VipsApiApplication` from `src/test/java` in the IDE; no Maven run goal is configured.
- Render docs: `asciidoctor VIPS.asciidoc` (it includes `VIPS-operations.asciidoc` as an appendix)
- Regenerate the operations catalogue (see the "Regenerating" section of `VIPS.asciidoc` for exact clones/commits):
  `python3 -I tools/gen_ops.py <vips-ffm>/core/src/main/java/app/photofox/vipsffm/VImage.java <libvips>/libvips VIPS-operations.asciidoc`

`VIPS-operations.asciidoc` is generated: never edit it by hand.

## Hard constraints (decisions recorded in VIPS.asciidoc)

- **D4: no classes in `src/main/java` until the module API is agreed with the user.** The user's view of the web API
  (curated endpoints vs. generic operation gateway, etc.) is still an open question: ask before writing main code.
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
- Tests that touch images need libvips installed (`brew install vips` / `apt install libvips42`); on macOS also set
  `DYLD_LIBRARY_PATH=/opt/homebrew/lib` or `-Dvipsffm.libpath.{vips,glib,gobject}.override`. No current test touches libvips.

## Repo notes

- `.idea/codeStyles` is a git submodule (`git@github.com:onacit/dot-idea-codestyles.git`) with the IDE code style.
- When decisions change, update the Decisions table and status section in `VIPS.asciidoc`.
