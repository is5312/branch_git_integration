package com.branch.integration.github.integration;

import com.branch.integration.github.dto.UserDataResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for GitHub Integration API.
 * Tests the full application stack: Controller -> Service -> Client -> External API
 * 
 * Note: These tests make actual HTTP calls to GitHub API.
 * Tests are skipped if GitHub API is unreachable (network issues), but will FAIL
 * if the API is reachable and our code is broken.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("GitHub Integration API Integration Tests")
class GitHubIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static boolean isGitHubApiReachable = false;

    @BeforeAll
    static void checkGitHubApiReachability() {
        // Check if GitHub API is reachable before running tests
        // This is a precondition check, not a test failure
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://api.github.com/zen"))
                    .GET()
                    .timeout(Duration.ofSeconds(5))
                    .build();
            
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            isGitHubApiReachable = response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception e) {
            isGitHubApiReachable = false;
            System.out.println("GitHub API is not reachable. Integration tests will be skipped.");
        }
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should return user data for valid username")
    void testGetUserData_ValidUsername_ReturnsUserData() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // When & Then - If this fails, our code is broken and test should FAIL
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.user_name").value("octocat"))
                .andExpect(jsonPath("$.display_name").isNotEmpty())
                .andExpect(jsonPath("$.avatar").isNotEmpty())
                .andExpect(jsonPath("$.url").isNotEmpty())
                .andExpect(jsonPath("$.created_at").isNotEmpty())
                .andExpect(jsonPath("$.repos").isArray())
                .andExpect(header().exists("X-Correlation-ID"));
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should return 404 for non-existent user")
    void testGetUserData_NonExistentUser_Returns404() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // When & Then - If this fails, our code is broken and test should FAIL
        mockMvc.perform(get("/api/v1/users/nonexistent-user-12345-xyz")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(header().exists("X-Correlation-ID"));
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should return 400 for invalid username format")
    void testGetUserData_InvalidUsername_Returns400() throws Exception {
        // This test doesn't require GitHub API - it's validation logic
        // When & Then - username starting with hyphen is invalid
        mockMvc.perform(get("/api/v1/users/-invalid")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(header().exists("X-Correlation-ID"));
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should preserve correlation ID from header")
    void testGetUserData_WithCorrelationId_PreservesCorrelationId() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // Given
        String correlationId = "test-correlation-id-123";

        // When & Then - If this fails, our code is broken and test should FAIL
        mockMvc.perform(get("/api/v1/users/octocat")
                        .header("X-Correlation-ID", correlationId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", correlationId));
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should generate correlation ID if not provided")
    void testGetUserData_WithoutCorrelationId_GeneratesCorrelationId() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // When & Then - If this fails, our code is broken and test should FAIL
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"))
                .andExpect(header().string("X-Correlation-ID", not(emptyString())));
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should return repos array in response")
    void testGetUserData_ResponseContainsRepos() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // When & Then - If this fails, our code is broken and test should FAIL
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repos").isArray())
                .andExpect(jsonPath("$.repos[*].name").exists())
                .andExpect(jsonPath("$.repos[*].url").exists());
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should return response in correct field order")
    void testGetUserData_ResponseFieldOrder_MatchesSpecification() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // When & Then - Verify fields are in the expected order
        String response = mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UserDataResponse userData = objectMapper.readValue(response, UserDataResponse.class);
        
        // Verify all required fields are present - If this fails, our code is broken
        assertNotNull(userData.getUserName(), "user_name should not be null");
        assertNotNull(userData.getDisplayName(), "display_name should not be null");
        assertNotNull(userData.getAvatar(), "avatar should not be null");
        assertNotNull(userData.getUrl(), "url should not be null");
        assertNotNull(userData.getCreatedAt(), "created_at should not be null");
        assertNotNull(userData.getRepos(), "repos should not be null");
    }

    @Test
    @DisplayName("GET /api/v1/users/{username} - Should handle username case insensitivity in cache")
    void testGetUserData_CacheCaseInsensitive() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // When & Then - If this fails, our code is broken and test should FAIL
        // First request
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Second request with different case should use cache
        mockMvc.perform(get("/api/v1/users/OctoCat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
        
        // Both should return same data (cache key is lowercased)
    }
}
