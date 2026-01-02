package com.branch.integration.github.health;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import java.net.http.HttpClient;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class GitHubApiHealthIndicatorTest {

    private HttpClient httpClient;

    @BeforeEach
    void setUp() {
        // Create a test HttpClient similar to the one in GitHubConfig
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Test
    void testHealth_ReturnsHealthStatus() {
        // Given
        GitHubApiHealthIndicator healthIndicator = new GitHubApiHealthIndicator(httpClient);

        // When
        Health health = healthIndicator.health();

        // Then
        assertNotNull(health);
        // The actual status depends on whether GitHub API is reachable
        assertTrue(health.getStatus() == Status.UP || health.getStatus() == Status.DOWN);
        assertNotNull(health.getDetails());
    }

    @Test
    void testHealth_AlwaysReturnsHealthObject() {
        // Given
        GitHubApiHealthIndicator healthIndicator = new GitHubApiHealthIndicator(httpClient);

        // When
        Health health = healthIndicator.health();

        // Then
        assertNotNull(health);
        assertNotNull(health.getStatus());
    }
}

