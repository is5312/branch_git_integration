package com.branch.integration.github.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Void> handleUserNotFound(UserNotFoundException e) {
        logger.debug("User not found: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Void> handleIllegalArgument(IllegalArgumentException e) {
        logger.debug("Invalid request: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    @ExceptionHandler(GitHubApiException.class)
    public ResponseEntity<Void> handleGitHubApiException(GitHubApiException e) {
        HttpStatus status = determineHttpStatus(e.getStatusCode());
        logger.error("GitHub API error ({}): {}", e.getStatusCode(), e.getMessage());
        return ResponseEntity.status(status).build();
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<Map<String, Object>> handleRateLimitExceeded(RateLimitExceededException e) {
        logger.warn("Rate limit exceeded: {}", e.getMessage());
        Map<String, Object> body = Map.of(
            "error", "Rate limit exceeded",
            "message", e.getMessage(),
            "retryAfter", e.getRetryAfterSeconds(),
            "limit", e.getLimit(),
            "remaining", e.getRemaining()
        );
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(e.getRetryAfterSeconds()))
                .header("X-RateLimit-Limit", String.valueOf(e.getLimit()))
                .header("X-RateLimit-Remaining", String.valueOf(e.getRemaining()))
                .body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Void> handleUnexpectedException(Exception e) {
        logger.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }

    private HttpStatus determineHttpStatus(int statusCode) {
        // Check specific status codes first
        if (statusCode == 504) {
            return HttpStatus.GATEWAY_TIMEOUT;
        } else if (statusCode == 429) {
            return HttpStatus.TOO_MANY_REQUESTS;
        } else if (statusCode >= 500) {
            return HttpStatus.BAD_GATEWAY;
        } else {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}

