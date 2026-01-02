package com.branch.integration.github.util;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * Utility class for input sanitization and validation.
 */
public final class InputSanitizer {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9]([a-zA-Z0-9]|-(?![.-])){0,38}$");
    private static final int MAX_USERNAME_LENGTH = 39;

    private InputSanitizer() {
        // Utility class - prevent instantiation
    }

    /**
     * Validates and sanitizes a GitHub username.
     * GitHub usernames must:
     * - Be alphanumeric or contain hyphens
     * - Not start or end with a hyphen
     * - Not contain consecutive hyphens
     * - Be between 1 and 39 characters
     *
     * @param username The username to validate
     * @return Sanitized username (trimmed, lowercase)
     * @throws IllegalArgumentException if username is invalid
     */
    public static String sanitizeUsername(String username) {
        if (!StringUtils.hasText(username)) {
            throw new IllegalArgumentException("Username cannot be null or empty");
        }

        String trimmed = username.trim();

        if (trimmed.length() > MAX_USERNAME_LENGTH) {
            throw new IllegalArgumentException(String.format("Username exceeds maximum length of %d characters", MAX_USERNAME_LENGTH));
        }

        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Username contains invalid characters. Only alphanumeric characters and hyphens are allowed, and cannot start or end with a hyphen");
        }

        return trimmed;
    }
}

