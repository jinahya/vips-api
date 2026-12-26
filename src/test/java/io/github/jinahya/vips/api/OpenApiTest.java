package io.github.jinahya.vips.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that springdoc (test scope) documents the module's endpoints from the controllers' annotations.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiTest {

    @Test
    void apiDocs_documentTheEndpoints() {
        final var result = mvc.get().uri("/v3/api-docs").exchange();
        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.paths['/images'].post.summary")
                .isEqualTo("Create an image");
        assertThat(result).bodyJson().extractingPath("$.paths['/images/{id}'].get.summary")
                .isEqualTo("Read an image");
        assertThat(result).bodyJson().extractingPath("$.paths['/images/{id}/operations'].post.summary")
                .isEqualTo("Create an operation on an image");
        assertThat(result).bodyJson().extractingPath(
                        "$.paths['/images/{id}/operations/{operationId}'].get.responses['200'].headers['Retry-After']")
                .isNotNull();
    }

    @Autowired
    private MockMvcTester mvc;
}
