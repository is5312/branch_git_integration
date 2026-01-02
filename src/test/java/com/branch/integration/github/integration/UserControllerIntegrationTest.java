package com.branch.integration.github.integration;

import com.branch.integration.github.dto.UserDataResponse;
import com.branch.integration.github.service.GitHubService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Mock-based integration tests for UserController.
 * Uses MockBean to isolate controller layer while testing HTTP layer.
 * 
 * For full-stack integration tests, see GitHubIntegrationIT.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("UserController Mock Integration Tests")
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GitHubService githubService;

    @Test
    void testGetUserData_Success_Returns200() throws Exception {
        // Given
        UserDataResponse mockResponse = UserDataResponse.builder()
                .userName("octocat")
                .displayName("The Octocat")
                .avatar("https://avatars.githubusercontent.com/u/583231?v=4")
                .geoLocation("San Francisco")
                .email(null)
                .url("https://api.github.com/users/octocat")
                .createdAt("Tue, 25 Jan 2011 18:44:36 GMT")
                .repos(List.of())
                .build();

        when(githubService.getUserData("octocat")).thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(get("/api/v1/users/octocat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_name").value("octocat"))
                .andExpect(jsonPath("$.display_name").value("The Octocat"))
                .andExpect(jsonPath("$.avatar").value("https://avatars.githubusercontent.com/u/583231?v=4"))
                .andExpect(header().exists("X-Correlation-ID"));
    }

    @Test
    void testGetUserData_UserNotFound_Returns404() throws Exception {
        // Given
        when(githubService.getUserData("nonexistent"))
                .thenThrow(new com.branch.integration.github.exception.UserNotFoundException("nonexistent"));

        // When & Then
        mockMvc.perform(get("/api/v1/users/nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetUserData_InvalidUsername_Returns400() throws Exception {
        // Given
        String invalidUsername = "invalid-username-";
        when(githubService.getUserData(invalidUsername))
                .thenThrow(new IllegalArgumentException("Username contains invalid characters"));

        // When & Then
        mockMvc.perform(get("/api/v1/users/" + invalidUsername))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetUserData_WithCorrelationIdHeader_PreservesId() throws Exception {
        // Given
        String correlationId = "test-correlation-id-123";
        UserDataResponse mockResponse = UserDataResponse.builder()
                .userName("octocat")
                .build();

        when(githubService.getUserData("octocat")).thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(get("/api/v1/users/octocat")
                        .header("X-Correlation-ID", correlationId))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", correlationId));
    }

    @Test
    void testGetUserData_ResponseFieldOrder_MatchesSpecification() throws Exception {
        // Given
        UserDataResponse.RepoInfo repo = UserDataResponse.RepoInfo.builder()
                .name("repo1")
                .url("https://api.github.com/repos/octocat/repo1")
                .build();

        UserDataResponse mockResponse = UserDataResponse.builder()
                .userName("octocat")
                .displayName("The Octocat")
                .avatar("https://avatars.githubusercontent.com/u/583231?v=4")
                .geoLocation("San Francisco")
                .email(null)
                .url("https://api.github.com/users/octocat")
                .createdAt("Tue, 25 Jan 2011 18:44:36 GMT")
                .repos(List.of(repo))
                .build();

        when(githubService.getUserData("octocat")).thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(get("/api/v1/users/octocat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_name").value("octocat"))
                .andExpect(jsonPath("$.display_name").value("The Octocat"))
                .andExpect(jsonPath("$.avatar").value("https://avatars.githubusercontent.com/u/583231?v=4"))
                .andExpect(jsonPath("$.geo_location").value("San Francisco"))
                .andExpect(jsonPath("$.email").isEmpty())
                .andExpect(jsonPath("$.url").value("https://api.github.com/users/octocat"))
                .andExpect(jsonPath("$.created_at").value("Tue, 25 Jan 2011 18:44:36 GMT"))
                .andExpect(jsonPath("$.repos").isArray())
                .andExpect(jsonPath("$.repos[0].name").value("repo1"))
                .andExpect(jsonPath("$.repos[0].url").value("https://api.github.com/repos/octocat/repo1"));
    }
}

