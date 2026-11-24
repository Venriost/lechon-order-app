package com.lechon.ordering.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Manila");

    /** Business date/time rules (48h scheduling, 24h cancellation) are evaluated in Asia/Manila. */
    @Bean
    Clock clock() { return Clock.system(BUSINESS_ZONE); }
}
