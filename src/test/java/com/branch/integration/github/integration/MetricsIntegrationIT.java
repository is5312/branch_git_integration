package com.branch.integration.github.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for Spring Boot Actuator metrics endpoints.
 * Verifies that metrics are properly collected and exposed.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Metrics Integration Tests")
class MetricsIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /actuator/metrics - Should list available metrics")
    void testMetricsEndpoint_ListsAvailableMetrics() throws Exception {
        // When & Then
        mockMvc.perform(get("/actuator/metrics")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.names").isArray())
                .andExpect(jsonPath("$.names").value(hasItem("http.server.requests")));
        // Note: Custom metrics (github.user.fetch, github.service.getUserData) 
        // may not be available until first request is made
    }

    @Test
    @DisplayName("GET /actuator/metrics/http.server.requests - Should return HTTP request metrics")
    void testHttpServerRequestsMetrics_ReturnsMetrics() throws Exception {
        // First, make a request to generate metrics
        mockMvc.perform(get("/api/v1/users/octocat"));

        // When & Then
        mockMvc.perform(get("/actuator/metrics/http.server.requests")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("http.server.requests"))
                .andExpect(jsonPath("$.measurements").isArray());
    }

    @Test
    @DisplayName("GET /actuator/metrics/github.user.fetch - Should return custom method metrics")
    void testGitHubUserFetchMetrics_ReturnsMetrics() throws Exception {
        // First, make a request to generate metrics
        try {
            mockMvc.perform(get("/api/v1/users/octocat"));
        } catch (Exception e) {
            // Ignore if GitHub API is unavailable
        }

        // When & Then - Metrics may not be available if request failed
        mockMvc.perform(get("/actuator/metrics/github.user.fetch")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("github.user.fetch"));
    }

    @Test
    @DisplayName("GET /actuator/metrics/cache.gets - Should return cache metrics")
    void testCacheMetrics_ReturnsMetrics() throws Exception {
        // First, make requests to populate cache
        mockMvc.perform(get("/api/v1/users/octocat"));
        mockMvc.perform(get("/api/v1/users/octocat")); // Second call should hit cache

        // When & Then
        mockMvc.perform(get("/actuator/metrics/cache.gets")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("cache.gets"))
                .andExpect(jsonPath("$.measurements").isArray());
    }
}

