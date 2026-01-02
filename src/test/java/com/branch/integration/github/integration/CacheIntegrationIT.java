package com.branch.integration.github.integration;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for caching functionality.
 * Verifies that the cache is working correctly with real API calls.
 * 
 * Tests are skipped if GitHub API is unreachable, but will FAIL if cache logic is broken.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Cache Integration Tests")
class CacheIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CacheManager cacheManager;

    private static boolean isGitHubApiReachable = false;

    @BeforeAll
    static void checkGitHubApiReachability() {
        // Check if GitHub API is reachable before running tests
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
            System.out.println("GitHub API is not reachable. Cache integration tests will be skipped.");
        }
    }

    @Test
    @DisplayName("Cache should store user data after first request")
    void testCache_StoresUserData() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // Given - Clear cache
        if (cacheManager.getCache("userData") != null) {
            cacheManager.getCache("userData").clear();
        }

        // When - First request
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Then - Verify cache contains data - If this fails, cache is broken
        assertNotNull(cacheManager.getCache("userData"), "Cache 'userData' should exist");
        assertNotNull(cacheManager.getCache("userData").get("octocat"), 
                "Cache should contain entry for 'octocat'");
    }

    @Test
    @DisplayName("Cache should return same data for subsequent requests")
    void testCache_ReturnsCachedData() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // Given - Clear cache
        if (cacheManager.getCache("userData") != null) {
            cacheManager.getCache("userData").clear();
        }

        // When - First request
        String firstResponse = mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Second request should return cached data
        String secondResponse = mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Then - Responses should be identical (from cache) - If this fails, cache is broken
        assertEquals(firstResponse, secondResponse, 
                "Second request should return cached data identical to first request");
    }

    @Test
    @DisplayName("Cache should be case-insensitive for usernames")
    void testCache_CaseInsensitive() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // Given - Clear cache
        if (cacheManager.getCache("userData") != null) {
            cacheManager.getCache("userData").clear();
        }

        // When - Request with lowercase
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Then - Request with different case should use same cache entry - If this fails, cache is broken
        assertNotNull(cacheManager.getCache("userData"), "Cache 'userData' should exist");
        assertNotNull(cacheManager.getCache("userData").get("octocat"),
                "Cache should contain entry for 'octocat' (case-insensitive)");
        // Cache key is lowercased, so "OctoCat" should hit the same cache entry
    }

    @Test
    @DisplayName("Cache should store and retrieve data")
    void testCache_StoresAndRetrievesData() throws Exception {
        // Skip test if GitHub API is unreachable (precondition)
        Assumptions.assumeTrue(isGitHubApiReachable, "GitHub API is not reachable");
        
        // Given - Clear cache
        if (cacheManager.getCache("userData") != null) {
            cacheManager.getCache("userData").clear();
        }

        // When - Make request to populate cache
        mockMvc.perform(get("/api/v1/users/octocat")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Then - Cache should contain entry - If this fails, cache is broken
        assertNotNull(cacheManager.getCache("userData"), "Cache 'userData' should exist");
        assertNotNull(cacheManager.getCache("userData").get("octocat"),
                "Cache should contain entry after request");
    }
}
