package io.github.carlosolles.vinylshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the vinyl shop service: REST API, OpenAPI docs and Actuator health,
 * and (from Task 07) the static frontend. One deployable for everything (ADR 0003).
 *
 * <p>Code is layered {@code controller → service → repository}, with {@code domain}
 * holding the model; each package's {@code package-info.java} states its rules.
 */
@SpringBootApplication
public class VinylShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(VinylShopApplication.class, args);
    }
}
