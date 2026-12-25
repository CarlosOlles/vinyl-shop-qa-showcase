package io.github.carlosolles.vinylshop;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Where the shop gets the current time (Task 85). Code that needs it asks for this bean
 * instead of calling {@code Instant.now()}, so a test can replace it with a fixed clock
 * and decide which day it is.
 * https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/Clock.html
 */
@Configuration
class ClockConfiguration {

    /** UTC: an instant has no time zone. {@code DiscountCode} knows which one its last day uses. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
