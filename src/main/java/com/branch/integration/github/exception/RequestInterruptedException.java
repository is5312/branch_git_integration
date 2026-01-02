package com.branch.integration.github.exception;

/**
 * Exception for interrupted requests.
 */
public class RequestInterruptedException extends RuntimeException {
    public RequestInterruptedException(String message, Throwable cause) {
        super(message, cause);
    }
}

