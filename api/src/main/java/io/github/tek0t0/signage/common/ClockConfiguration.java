package io.github.tek0t0.signage.common;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The application's only source of "now". Inject {@link Clock} and use {@code Instant.now(clock)}; never
 * call {@code Instant.now()} directly, so tests can fix the time (validity windows, upload expiry,
 * cleanup job).
 */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
