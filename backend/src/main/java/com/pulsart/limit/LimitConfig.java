package com.pulsart.limit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.time.InstantSource;

/** All limits in one place. Each is found by its name, so a parameter has to be called the same. */
@Configuration
class LimitConfig {

    private final InstantSource clock = InstantSource.system();

    /** Wrong passwords for one account. */
    @Bean
    RateLimiter loginsPerEmail() {
        return new RateLimiter(10, Duration.ofMinutes(15), clock);
    }

    /** Wrong passwords for any account. Higher, because a whole studio can share one address. */
    @Bean
    RateLimiter loginsPerAddress() {
        return new RateLimiter(50, Duration.ofMinutes(15), clock);
    }

    /** Also counts wrong invite codes. */
    @Bean
    RateLimiter signUpsPerAddress(@Value("${limits.sign-ups-per-hour}") int maximum) {
        return new RateLimiter(maximum, Duration.ofHours(1), clock);
    }

    @Bean
    RateLimiter commentsPerLink() {
        return new RateLimiter(30, Duration.ofMinutes(10), clock);
    }
}
