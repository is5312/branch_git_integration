package com.branch.integration.github.service;

import com.branch.integration.github.client.GitHubApiClient;
import io.micrometer.core.annotation.Timed;
import com.branch.integration.github.dto.GitHubRepoResponse;
import com.branch.integration.github.dto.GitHubUserResponse;
import com.branch.integration.github.dto.UserDataResponse;
import com.branch.integration.github.exception.GitHubApiException;
import com.branch.integration.github.exception.RequestInterruptedException;
import com.branch.integration.github.exception.UserNotFoundException;
import com.branch.integration.github.util.InputSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Service
public class GitHubServiceImpl implements GitHubService {

    private static final Logger logger = LoggerFactory.getLogger(GitHubServiceImpl.class);

    private static final DateTimeFormatter formatter = DateTimeFormatter
            .ofPattern("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH)
            .withZone(ZoneId.of("GMT"));

    private final GitHubApiClient gitHubApiClient;
    private final Executor virtualThreadExecutor;

    @Value("${github.api.timeout.seconds:10}")
    private int timeoutSeconds;

    public GitHubServiceImpl(GitHubApiClient gitHubApiClient,
            @Qualifier("virtualThreadExecutor") Executor virtualThreadExecutor) {
        this.gitHubApiClient = gitHubApiClient;
        this.virtualThreadExecutor = virtualThreadExecutor;
    }

    @Override
    @Cacheable(value = "userData", key = "#username.toLowerCase()")
    @Timed(value = "github.service.getUserData", description = "Fetch user data from GitHub API with caching")
    public UserDataResponse getUserData(String username) {
        // Validate and sanitize input
        String sanitizedUsername = InputSanitizer.sanitizeUsername(username);

        logger.debug("Fetching user data for: {}", sanitizedUsername);

        try {
            // Fetch user and repos in parallel using virtual threads
            CompletableFuture<GitHubUserResponse> userFuture = CompletableFuture
                    .supplyAsync(() -> {
                        try {
                            return gitHubApiClient.fetchUser(sanitizedUsername);
                        } catch (RuntimeException e) {
                            // Check if interrupted during retry
                            if (Thread.currentThread().isInterrupted()) {
                                throw new RequestInterruptedException("Request interrupted during fetchUser", e);
                            }
                            throw e;
                        }
                    }, virtualThreadExecutor)
                    .orTimeout(timeoutSeconds * 2L, TimeUnit.SECONDS)
                    .thenApply(user -> {
                        if (Thread.currentThread().isInterrupted()) {
                            Thread.currentThread().interrupt();
                            throw new RequestInterruptedException("Request interrupted during processing",
                                    new InterruptedException("Thread interrupted"));
                        }
                        logger.debug("Successfully fetched user data for: {}", sanitizedUsername);
                        if (user == null) {
                            throw new UserNotFoundException(sanitizedUsername);
                        }
                        return user;
                    });

            CompletableFuture<List<GitHubRepoResponse>> reposFuture = CompletableFuture
                    .supplyAsync(() -> {
                        try {
                            return gitHubApiClient.fetchRepos(sanitizedUsername);
                        } catch (RuntimeException e) {
                            if (Thread.currentThread().isInterrupted()) {
                                throw new RequestInterruptedException("Request interrupted during fetchRepos", e);
                            }
                            throw e;
                        }
                    }, virtualThreadExecutor)
                    .orTimeout(timeoutSeconds * 2L, TimeUnit.SECONDS)
                    .thenApply(repos -> {
                        if (Thread.currentThread().isInterrupted()) {
                            Thread.currentThread().interrupt();
                            throw new RequestInterruptedException("Request interrupted during processing",
                                    new InterruptedException("Thread interrupted"));
                        }
                        logger.debug("Successfully fetched {} repositories for: {}",
                                repos != null ? repos.size() : 0, sanitizedUsername);
                        return repos != null ? repos : List.of();
                    });

            // Wait for both to complete
            CompletableFuture<Void> allFutures = CompletableFuture.allOf(userFuture, reposFuture);
            try {
                allFutures.get(timeoutSeconds * 2L, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                userFuture.cancel(true);
                reposFuture.cancel(true);
                logger.warn("Request interrupted while waiting for API responses");
                throw new RequestInterruptedException("Request interrupted while waiting for responses", e);
            }

            GitHubUserResponse userResponse;
            List<GitHubRepoResponse> reposResponse;
            try {
                userResponse = userFuture.get();
                reposResponse = reposFuture.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Request interrupted while retrieving API responses");
                throw new RequestInterruptedException("Request interrupted while retrieving responses", e);
            }

            // Assemble Response
            UserDataResponse.UserDataResponseBuilder responseBuilder = UserDataResponse.builder()
                    .userName(userResponse.getLogin())
                    .displayName(userResponse.getName())
                    .avatar(userResponse.getAvatarUrl())
                    .geoLocation(userResponse.getLocation())
                    .email(userResponse.getEmail())
                    .url(userResponse.getUrl());

            if (userResponse.getCreatedAt() != null) {
                responseBuilder.createdAt(formatDate(userResponse.getCreatedAt()));
            }

            if (reposResponse != null && !reposResponse.isEmpty()) {
                List<UserDataResponse.RepoInfo> repos = reposResponse.stream()
                        .map(repo -> UserDataResponse.RepoInfo.builder()
                                .name(repo.getName())
                                .url(repo.getUrl())
                                .build())
                        .collect(Collectors.toList());
                responseBuilder.repos(repos);
            }

            UserDataResponse response = responseBuilder.build();
            logger.debug("Successfully processed user data for: {}", sanitizedUsername);
            return response;

        } catch (TimeoutException e) {
            logger.error("Timeout fetching user data for username: {}", sanitizedUsername);
            throw new GitHubApiException(504, "Request timeout");
        } catch (RequestInterruptedException | UserNotFoundException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error fetching user data for username: {}", sanitizedUsername, e);
            if (e.getCause() instanceof GitHubApiException) {
                throw (GitHubApiException) e.getCause();
            }
            // Handle CancellationException if future cancelled (implied by Future.get
            // wrapping)
            if (e.getCause() instanceof UserNotFoundException) {
                throw (UserNotFoundException) e.getCause();
            }
            throw new GitHubApiException(500, String.format("Failed to fetch user data - %s", e.getMessage()));
        }
    }

    private String formatDate(String isoDateString) {
        try {
            Instant instant = Instant.parse(isoDateString);
            return formatter.format(instant);
        } catch (Exception e) {
            logger.warn("Failed to parse date: {}, returning original value", isoDateString, e);
            return isoDateString;
        }
    }
}
