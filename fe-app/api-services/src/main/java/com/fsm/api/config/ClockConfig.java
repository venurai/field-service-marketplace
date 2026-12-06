package com.fsm.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    /** Single UTC clock for the whole application. Inject Clock instead of calling Instant.now(). */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
