package io.github.jinahya.vips.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * A Spring Boot application that hosts this module for testing. It lives in {@code src/test/java}, so it is not part of
 * the published artifact.
 */
@SpringBootApplication
public class VipsApiApplication {

    public static void main(final String... args) {
        SpringApplication.run(VipsApiApplication.class, args);
    }
}
