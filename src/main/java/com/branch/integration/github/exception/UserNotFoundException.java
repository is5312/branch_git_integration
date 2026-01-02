package com.branch.integration.github.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String username) {
        super(String.format("User not found - username: %s", username));
    }
}

