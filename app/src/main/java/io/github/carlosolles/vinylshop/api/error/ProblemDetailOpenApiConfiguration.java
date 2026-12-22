package io.github.carlosolles.vinylshop.api.error;

import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Corrects the generated OpenAPI schema of {@code ProblemDetail}, a Spring class
 * that cannot be annotated here. It changes only the documentation, never a
 * response.
 */
@Configuration
class ProblemDetailOpenApiConfiguration {

    /**
     * {@code instance} is the request path ({@code docs/api-conventions.md}, section
     * 7), a relative reference. springdoc describes every {@code java.net.URI} as
     * {@code format: uri}, an absolute URI, which rejects it; RFC 9457 defines the
     * member as a {@code uri-reference}.
     * https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.5
     * https://springdoc.org/faq.html
     */
    @Bean
    OpenApiCustomizer problemInstanceIsAUriReference() {
        return openApi -> {
            Schema<?> problemDetail = openApi.getComponents().getSchemas().get("ProblemDetail");
            problemDetail.getProperties().get("instance").setFormat("uri-reference");
        };
    }
}
