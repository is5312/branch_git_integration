package com.branch.integration.github.config;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configuration for rate limiting using Resilience4j.
 * Implements token bucket algorithm for rate limiting.
 */
@Configuration
public class RateLimitConfig {

    @Value("${rate-limit.requests-per-minute:60}")
    private int requestsPerMinute;

    @Value("${rate-limit.window-size-seconds:60}")
    private int windowSizeSeconds;

    @Value("${rate-limit.timeout-duration-seconds:0}")
    private int timeoutDurationSeconds;

    @Bean
    public RateLimiterRegistry rateLimiterRegistry() {
        RateLimiterConfig config = RateLimiterConfig.custom()
                // Limit refresh period (window size)
                .limitRefreshPeriod(Duration.ofSeconds(windowSizeSeconds))
                // Number of permissions per refresh period
                .limitForPeriod(requestsPerMinute)
                // Timeout duration (0 = fail fast, no waiting)
                .timeoutDuration(Duration.ofSeconds(timeoutDurationSeconds))
                .build();

        return RateLimiterRegistry.of(config);
    }

    @Bean
    public RateLimiter apiRateLimiter(RateLimiterRegistry rateLimiterRegistry) {
        return rateLimiterRegistry.rateLimiter("apiRateLimiter");
    }
}

