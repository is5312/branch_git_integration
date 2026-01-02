package com.branch.integration.github.exception;

/**
 * Exception thrown when rate limit is exceeded.
 */
public class RateLimitExceededException extends RuntimeException {
    
    private final long retryAfterSeconds;
    private final int limit;
    private final int remaining;
    
    public RateLimitExceededException(String message, long retryAfterSeconds, int limit, int remaining) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
        this.limit = limit;
        this.remaining = remaining;
    }
    
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
    
    public int getLimit() {
        return limit;
    }
    
    public int getRemaining() {
        return remaining;
    }
}

