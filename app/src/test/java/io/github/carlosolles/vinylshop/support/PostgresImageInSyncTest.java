package io.github.carlosolles.vinylshop.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Keeps the Testcontainers image and the Docker Compose image identical.
 *
 * <p><b>Layer:</b> unit (reads two values; no Spring context, no Docker).
 *
 * <p><b>Risk covered:</b> someone bumps PostgreSQL in {@code docker-compose.yml}
 * but not in {@link PostgresTestcontainer} (or the reverse), so the integration
 * tests quietly run on a different server than local development and CI.
 *
 * <p><b>Why this layer:</b> it is a comparison of two strings in two files;
 * nothing needs to run to catch it.
 *
 * <p><b>Real vs mocked:</b> the real {@code docker-compose.yml} from the
 * repository root and the real constant; nothing is mocked.
 */
class PostgresImageInSyncTest {

    /** The {@code image:} line of the {@code postgres} service, the only postgres image in Compose. */
    private static final Pattern COMPOSE_POSTGRES_IMAGE =
            Pattern.compile("^\\s*image:\\s*[\"']?(postgres:[^\"'\\s]+)", Pattern.MULTILINE);

    @Test
    void testcontainerUsesTheSameImageAsCompose() throws IOException {
        // Gradle runs tests with the module directory (app/) as working directory.
        String compose = Files.readString(Path.of("..", "docker-compose.yml"));
        Matcher matcher = COMPOSE_POSTGRES_IMAGE.matcher(compose);

        assertThat(matcher.find()).as("postgres image in docker-compose.yml").isTrue();
        assertThat(PostgresTestcontainer.IMAGE).isEqualTo(matcher.group(1));
    }
}
