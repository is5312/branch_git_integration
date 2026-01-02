package com.branch.integration.github.client;

import com.branch.integration.github.dto.GitHubRepoResponse;
import com.branch.integration.github.dto.GitHubUserResponse;
import com.branch.integration.github.exception.GitHubApiException;
import com.branch.integration.github.exception.GitHubServerException;
import com.branch.integration.github.exception.NetworkException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Component
public class GitHubApiClient {

    private static final Logger logger = LoggerFactory.getLogger(GitHubApiClient.class);
    private static final String GITHUB_API_BASE_URL = "https://api.github.com";
    private static final String USER_AGENT = "GitHubIntegration/1.0.0";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Value("${github.api.timeout.seconds:10}")
    private int timeoutSeconds;

    @Value("${github.api.max-response-size-bytes:10485760}")
    private int maxResponseSizeBytes;

    public GitHubApiClient(HttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Retryable(retryFor = { NetworkException.class,
            GitHubServerException.class }, maxAttemptsExpression = "${github.api.retry.max-attempts:3}", backoff = @Backoff(delayExpression = "${github.api.retry.delay:1000}", multiplierExpression = "${github.api.retry.multiplier:2.0}"))
    public GitHubUserResponse fetchUser(String username) {
        logger.debug("Attempting to fetch user data from GitHub API for: {}", username);
        URI uri = buildUri("/users/{username}", username);
        HttpResponse<String> response = sendRequest(uri);

        try {
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return objectMapper.readValue(response.body(), GitHubUserResponse.class);
            } else if (response.statusCode() == 404) {
                return null;
            } else if (response.statusCode() >= 500 || response.statusCode() == 429) {
                throw new GitHubServerException(response.statusCode(), response.body());
            } else {
                throw new GitHubApiException(response.statusCode(), response.body());
            }
        } catch (IOException e) {
            throw new NetworkException("Error parsing response", e);
        }
    }

    @Retryable(retryFor = { NetworkException.class,
            GitHubServerException.class }, maxAttemptsExpression = "${github.api.retry.max-attempts:3}", backoff = @Backoff(delayExpression = "${github.api.retry.delay:1000}", multiplierExpression = "${github.api.retry.multiplier:2.0}"))
    public List<GitHubRepoResponse> fetchRepos(String username) {
        logger.debug("Attempting to fetch repositories from GitHub API for: {}", username);
        URI uri = buildUri("/users/{username}/repos", username);
        HttpResponse<String> response = sendRequest(uri);

        try {
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                GitHubRepoResponse[] repos = objectMapper.readValue(response.body(), GitHubRepoResponse[].class);
                return List.of(repos);
            } else if (response.statusCode() >= 500 || response.statusCode() == 429) {
                throw new GitHubServerException(response.statusCode(), response.body());
            } else {
                throw new GitHubApiException(response.statusCode(), response.body());
            }
        } catch (IOException e) {
            throw new NetworkException("Error parsing response", e);
        }
    }

    private HttpResponse<String> sendRequest(URI uri) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .GET()
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            String body = response.body();
            if (body != null && body.length() > maxResponseSizeBytes) {
                logger.warn("Response size {} exceeds maximum allowed size {} for URI: {}",
                        body.length(), maxResponseSizeBytes, uri);
                throw new GitHubApiException(413, "Response too large");
            }

            return response;
        } catch (IOException e) {
            throw new NetworkException("Network error during request", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Request interrupted", e);
        }
    }

    private URI buildUri(String pathTemplate, String username) {
        return UriComponentsBuilder.fromUriString(GITHUB_API_BASE_URL)
                .path(pathTemplate)
                .buildAndExpand(username)
                .toUri();
    }
}
