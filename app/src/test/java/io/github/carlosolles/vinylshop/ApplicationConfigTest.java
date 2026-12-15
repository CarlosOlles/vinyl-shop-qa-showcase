package io.github.carlosolles.vinylshop;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * Guards {@code application.yml} against committed database secrets.
 *
 * <p><b>Layer:</b> unit (reads the YAML file; no Spring context).
 *
 * <p><b>Risk covered:</b> a real password or username committed to a public
 * repository, either as a literal value or hidden as a placeholder fallback such
 * as {@code ${DB_PASSWORD:secret}}, in any profile document.
 *
 * <p><b>Why this layer:</b> the rule is about the file's content, so reading the
 * file is the cheapest check that can catch it; starting the app would not, because
 * a hard-coded password works just as well as one from the environment.
 *
 * <p><b>Real vs mocked:</b> the real {@code application.yml} from the classpath,
 * parsed with Spring Boot's own YAML loader; nothing is mocked.
 */
class ApplicationConfigTest {

    /** A bare placeholder: {@code ${NAME}} with no {@code :default} part. */
    private static final Pattern ENV_PLACEHOLDER_WITHOUT_DEFAULT =
            Pattern.compile("^\\$\\{[A-Z][A-Z0-9_]*}$");

    private static List<PropertySource<?>> documents;

    @BeforeAll
    static void loadApplicationYaml() throws IOException {
        // One PropertySource per YAML document: the defaults plus each profile.
        documents = new YamlPropertySourceLoader()
                .load("application.yml", new ClassPathResource("application.yml"));
    }

    @Test
    void credentialsAreEnvironmentPlaceholdersWithoutDefaultsInEveryProfile() {
        int credentialsChecked = 0;
        for (PropertySource<?> document : documents) {
            for (String key : ((EnumerablePropertySource<?>) document).getPropertyNames()) {
                if (key.endsWith(".username") || key.endsWith(".password")) {
                    assertThat(String.valueOf(document.getProperty(key)))
                            .as("%s in %s", key, document.getName())
                            .matches(ENV_PLACEHOLDER_WITHOUT_DEFAULT);
                    credentialsChecked++;
                }
            }
        }
        // Without this, renaming the keys would make the test pass by checking nothing.
        assertThat(credentialsChecked).isGreaterThanOrEqualTo(2);
    }

    @Test
    void datasourceUrlsComeFromTheEnvironmentAndCarryNoCredentials() {
        int urlsChecked = 0;
        for (PropertySource<?> document : documents) {
            Object url = document.getProperty("spring.datasource.url");
            if (url == null) {
                continue;
            }
            // A local default URL is allowed, but JDBC URLs can also carry
            // credentials (?user=...&password=...), which must never be committed.
            assertThat(String.valueOf(url))
                    .as("spring.datasource.url in %s", document.getName())
                    .startsWith("${")
                    .doesNotContainIgnoringCase("password")
                    .doesNotContainIgnoringCase("user=");
            urlsChecked++;
        }
        assertThat(urlsChecked).isGreaterThanOrEqualTo(1);
    }
}
