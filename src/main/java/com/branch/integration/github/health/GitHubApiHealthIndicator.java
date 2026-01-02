package com.branch.integration.github.health;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class GitHubApiHealthIndicator implements HealthIndicator {

    private static final Logger logger = LoggerFactory.getLogger(GitHubApiHealthIndicator.class);
    private static final String GITHUB_API_HEALTH_URL = "https://api.github.com/zen";
    private static final int HEALTH_CHECK_TIMEOUT_SECONDS = 5;

    private final HttpClient httpClient;

    /**
     * Constructor that injects the centralized HttpClient from GitHubConfig.
     * This ensures consistency with the main application HttpClient configuration
     * (virtual threads, connection pooling, timeouts, etc.).
     *
     * @param httpClient The HttpClient bean configured in GitHubConfig
     */
    public GitHubApiHealthIndicator(@Qualifier("gitHubHttpClient") HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public Health health() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GITHUB_API_HEALTH_URL))
                    .GET()
                    .timeout(Duration.ofSeconds(HEALTH_CHECK_TIMEOUT_SECONDS))
                    .build();

            HttpResponse<String> response;
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Health check interrupted");
                return Health.down()
                        .withDetail("status", "Health check interrupted")
                        .withDetail("error", "InterruptedException")
                        .build();
            }

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return Health.up()
                        .withDetail("status", "GitHub API is reachable")
                        .withDetail("responseTime", "OK")
                        .build();
            } else if (response.statusCode() == 403) {
                // Rate limited but API is up
                return Health.up()
                        .withDetail("status", "GitHub API is reachable but rate limited")
                        .withDetail("responseCode", response.statusCode())
                        .build();
            } else {
                return Health.down()
                        .withDetail("status", "GitHub API returned error")
                        .withDetail("responseCode", response.statusCode())
                        .build();
            }
        } catch (Exception e) {
            logger.warn("GitHub API health check failed: {}", e.getMessage());
            return Health.down()
                    .withDetail("status", "GitHub API is unreachable")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}

