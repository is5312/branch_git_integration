package com.branch.integration.github.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void testHandleUserNotFound_ReturnsNotFound() {
        // Given
        UserNotFoundException exception = new UserNotFoundException("nonexistent");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleUserNotFound(exception);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void testHandleIllegalArgument_ReturnsBadRequest() {
        // Given
        IllegalArgumentException exception = new IllegalArgumentException("Invalid username");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleIllegalArgument(exception);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void testHandleGitHubApiException_500_ReturnsBadGateway() {
        // Given
        GitHubApiException exception = new GitHubApiException(500, "Internal server error");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleGitHubApiException(exception);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
    }

    @Test
    void testHandleGitHubApiException_429_ReturnsTooManyRequests() {
        // Given
        GitHubApiException exception = new GitHubApiException(429, "Rate limit exceeded");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleGitHubApiException(exception);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
    }

    @Test
    void testHandleGitHubApiException_504_ReturnsGatewayTimeout() {
        // Given
        GitHubApiException exception = new GitHubApiException(504, "Gateway timeout");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleGitHubApiException(exception);

        // Then
        assertNotNull(response);
        // Based on determineHttpStatus: 504 maps to GATEWAY_TIMEOUT
        HttpStatus expectedStatus = HttpStatus.GATEWAY_TIMEOUT;
        assertEquals(expectedStatus, response.getStatusCode(), 
                "Expected GATEWAY_TIMEOUT for status code 504");
    }

    @Test
    void testHandleGitHubApiException_400_ReturnsInternalServerError() {
        // Given
        GitHubApiException exception = new GitHubApiException(400, "Bad request");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleGitHubApiException(exception);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void testHandleUnexpectedException_ReturnsInternalServerError() {
        // Given
        RuntimeException exception = new RuntimeException("Unexpected error");

        // When
        ResponseEntity<Void> response = exceptionHandler.handleUnexpectedException(exception);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }
}

