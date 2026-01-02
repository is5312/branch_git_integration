package com.branch.integration.github.filter;

import com.branch.integration.github.exception.RateLimitExceededException;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/**
 * HTTP-level rate limiting filter using Resilience4j RateLimiter.
 * Implements industry-standard rate limiting with proper HTTP headers.
 */
@Component
@Order(1) // Execute before other filters
public class RateLimitingFilter extends OncePerRequestFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitingFilter.class);
    private static final String RATE_LIMITER_NAME = "apiRateLimiter";
    private static final String X_RATE_LIMIT_LIMIT = "X-RateLimit-Limit";
    private static final String X_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";
    private static final String X_RATE_LIMIT_RESET = "X-RateLimit-Reset";
    private static final String RETRY_AFTER = "Retry-After";

    private final RateLimiterRegistry rateLimiterRegistry;
    private final RateLimiter rateLimiter;

    @Value("${rate-limit.requests-per-minute:60}")
    private int requestsPerMinute;

    @Value("${rate-limit.window-size-seconds:60}")
    private int windowSizeSeconds;

    public RateLimitingFilter(RateLimiterRegistry rateLimiterRegistry) {
        this.rateLimiterRegistry = rateLimiterRegistry;
        this.rateLimiter = rateLimiterRegistry.rateLimiter(RATE_LIMITER_NAME);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                     FilterChain filterChain) throws ServletException, IOException {
        
        // Skip rate limiting for actuator endpoints
        String path = request.getRequestURI();
        if (path.startsWith("/actuator") || path.startsWith("/swagger-ui") || path.startsWith("/api-docs")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Try to acquire permission from rate limiter (non-blocking)
            boolean permissionAcquired = rateLimiter.acquirePermission();
            
            if (!permissionAcquired) {
                // Rate limit exceeded
                handleRateLimitExceeded(response);
                return;
            }

            // Add rate limit headers to response
            addRateLimitHeaders(response);

            // Continue with the request
            filterChain.doFilter(request, response);

        } catch (Exception e) {
            logger.error("Error in rate limiting filter", e);
            handleRateLimitExceeded(response);
        }
    }

    private void addRateLimitHeaders(HttpServletResponse response) {
        io.github.resilience4j.ratelimiter.RateLimiter.Metrics metrics = rateLimiter.getMetrics();
        
        // Calculate remaining permits
        int availablePermissions = (int) metrics.getAvailablePermissions();
        int limit = requestsPerMinute;
        int remaining = Math.max(0, availablePermissions);
        
        // Calculate reset time (current time + window size)
        long resetTime = System.currentTimeMillis() / 1000 + windowSizeSeconds;
        
        response.setHeader(X_RATE_LIMIT_LIMIT, String.valueOf(limit));
        response.setHeader(X_RATE_LIMIT_REMAINING, String.valueOf(remaining));
        response.setHeader(X_RATE_LIMIT_RESET, String.valueOf(resetTime));
    }

    private void handleRateLimitExceeded(HttpServletResponse response) throws IOException {
        logger.warn("Rate limit exceeded for request");
        
        // Calculate retry after time based on window size
        // The rate limiter will reset after the window period
        long retryAfterSeconds = windowSizeSeconds;
        
        // Set rate limit headers even on rejection
        response.setHeader(X_RATE_LIMIT_LIMIT, String.valueOf(requestsPerMinute));
        response.setHeader(X_RATE_LIMIT_REMAINING, "0");
        response.setHeader(X_RATE_LIMIT_RESET, String.valueOf(System.currentTimeMillis() / 1000 + retryAfterSeconds));
        response.setHeader(RETRY_AFTER, String.valueOf(retryAfterSeconds));
        
        // Set HTTP 429 status
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        // Write error response body
        String errorBody = String.format(
            "{\"error\":\"Rate limit exceeded\",\"message\":\"Too many requests. Please try again after %d seconds.\",\"retryAfter\":%d}",
            retryAfterSeconds,
            retryAfterSeconds
        );
        response.getWriter().write(errorBody);
        response.getWriter().flush();
    }
}

