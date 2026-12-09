package com.example.mlssearch.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Provides the application's UTC clock as an injectable Spring bean. */
@Configuration
public class TimeConfiguration {

    /** Creates the UTC clock used for recency calculations. */
    @Bean
    public Clock applicationClock() {
        return Clock.systemUTC();
    }
}
