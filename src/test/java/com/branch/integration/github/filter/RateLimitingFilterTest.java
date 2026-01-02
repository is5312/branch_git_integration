package com.branch.integration.github.filter;

import com.branch.integration.github.config.RateLimitConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = {RateLimitConfig.class, RateLimitingFilter.class})
@TestPropertySource(properties = {
    "rate-limit.requests-per-minute=5",
    "rate-limit.window-size-seconds=60",
    "rate-limit.timeout-duration-seconds=0"
})
@DisplayName("Rate Limiting Filter Tests")
class RateLimitingFilterTest {

    @Autowired
    private RateLimiterRegistry rateLimiterRegistry;

    @Autowired
    private RateLimitingFilter rateLimitingFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain filterChain;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = new MockFilterChain();
        
        request.setRequestURI("/api/v1/users/octocat");
        request.setMethod("GET");
    }

    @Test
    @DisplayName("Should include rate limit headers in response")
    void testRateLimitHeaders() throws Exception {
        rateLimitingFilter.doFilter(request, response, filterChain);
        
        assertNotNull(response.getHeader("X-RateLimit-Limit"), "Should include limit header");
        assertNotNull(response.getHeader("X-RateLimit-Remaining"), "Should include remaining header");
        assertNotNull(response.getHeader("X-RateLimit-Reset"), "Should include reset header");
    }

    @Test
    @DisplayName("Should skip rate limiting for actuator endpoints")
    void testSkipRateLimitingForActuator() throws Exception {
        request.setRequestURI("/actuator/health");
        response = new MockHttpServletResponse();
        
        rateLimitingFilter.doFilter(request, response, filterChain);
        
        // Actuator should not have rate limit headers
        assertNull(response.getHeader("X-RateLimit-Limit"), "Actuator should not have rate limit headers");
    }

    @Test
    @DisplayName("Rate limiter registry should be configured")
    void testRateLimiterRegistry() {
        assertNotNull(rateLimiterRegistry, "Rate limiter registry should be configured");
        assertNotNull(rateLimiterRegistry.rateLimiter("apiRateLimiter"), "API rate limiter should exist");
    }
}
