package io.github.carlosolles.vinylshop.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The real PostgreSQL every database-backed test runs against (ADR 0001,
 * {@code docs/adr/0001-testcontainers-instead-of-h2.md}: no H2).
 * Import it with {@code @Import(PostgresTestcontainer.class)} on a
 * {@code @SpringBootTest} or a slice test such as {@code @DataJpaTest}.
 *
 * <p><b>Why a Spring bean and not a JUnit {@code @Container} field:</b> Spring
 * starts container beans before every other bean and stops them after the
 * application context closes. The TestContext Framework caches that context, so
 * every test class with the same configuration shares one context and one
 * container for the whole run. A JUnit-managed static container would be stopped
 * after its test class while the cached context still pointed at it.
 * https://docs.spring.io/spring-boot/reference/testing/testcontainers.html
 *
 * <p><b>Why {@code @ServiceConnection}:</b> Spring Boot derives the JDBC URL,
 * username and password from the running container and gives them to the
 * DataSource and Flyway, so tests need no {@code DB_*} variables and never see
 * the {@code application.yml} placeholders (ADR 0007).
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestcontainer {

    /**
     * Must stay identical to the {@code postgres} service image in
     * {@code docker-compose.yml}, so tests run on the same server as local
     * development and CI; {@code PostgresImageInSyncTest} fails if they drift.
     * The minor version is pinned on purpose (see the comment in Compose).
     */
    public static final String IMAGE = "postgres:18.7-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(IMAGE);
    }
}
