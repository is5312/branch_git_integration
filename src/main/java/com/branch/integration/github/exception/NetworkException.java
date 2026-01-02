package com.branch.integration.github.exception;

/**
 * Exception for network-related errors (IO, connection issues).
 */
public class NetworkException extends RuntimeException {
    public NetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}

