package com.branch.integration.github.client;

import com.branch.integration.github.dto.GitHubRepoResponse;
import com.branch.integration.github.dto.GitHubUserResponse;
import com.branch.integration.github.exception.GitHubApiException;
import com.branch.integration.github.exception.GitHubServerException;
import com.branch.integration.github.exception.NetworkException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GitHubApiClientTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private HttpResponse<String> httpResponse;

    private GitHubApiClient gitHubApiClient;

    @BeforeEach
    void setUp() {
        gitHubApiClient = new GitHubApiClient(httpClient, objectMapper);
        ReflectionTestUtils.setField(gitHubApiClient, "timeoutSeconds", 10);
        ReflectionTestUtils.setField(gitHubApiClient, "maxResponseSizeBytes", 10485760);
    }

    @Test
    void testFetchUser_Success_ReturnsUserResponse() throws Exception {
        // Given
        String username = "octocat";
        String responseBody = "{\"login\":\"octocat\",\"name\":\"The Octocat\"}";
        GitHubUserResponse expectedUser = new GitHubUserResponse();
        expectedUser.setLogin("octocat");

        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(responseBody);
        when(objectMapper.readValue(responseBody, GitHubUserResponse.class)).thenReturn(expectedUser);

        // When
        GitHubUserResponse result = gitHubApiClient.fetchUser(username);

        // Then
        assertNotNull(result);
        assertEquals("octocat", result.getLogin());
        verify(httpClient, times(1)).send(any(HttpRequest.class), any());
    }

    @Test
    void testFetchUser_NotFound_ReturnsNull() throws Exception {
        // Given
        String username = "nonexistent";
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(404);

        // When
        GitHubUserResponse result = gitHubApiClient.fetchUser(username);

        // Then
        assertNull(result);
    }

    @Test
    void testFetchUser_ServerError_ThrowsGitHubServerException() throws Exception {
        // Given
        String username = "octocat";
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(500);
        when(httpResponse.body()).thenReturn("Internal Server Error");

        // When & Then
        assertThrows(GitHubServerException.class, () -> {
            gitHubApiClient.fetchUser(username);
        });
    }

    @Test
    void testFetchUser_RateLimit_ThrowsGitHubServerException() throws Exception {
        // Given
        String username = "octocat";
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(429);
        when(httpResponse.body()).thenReturn("Rate limit exceeded");

        // When & Then
        assertThrows(GitHubServerException.class, () -> {
            gitHubApiClient.fetchUser(username);
        });
    }

    @Test
    void testFetchUser_ClientError_ThrowsGitHubApiException() throws Exception {
        // Given
        String username = "octocat";
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(403);
        when(httpResponse.body()).thenReturn("Forbidden");

        // When & Then
        assertThrows(GitHubApiException.class, () -> {
            gitHubApiClient.fetchUser(username);
        });
    }


    @Test
    void testFetchRepos_Success_ReturnsReposList() throws Exception {
        // Given
        String username = "octocat";
        String responseBody = "[{\"name\":\"repo1\",\"url\":\"https://api.github.com/repos/octocat/repo1\"}]";
        GitHubRepoResponse[] reposArray = new GitHubRepoResponse[1];
        reposArray[0] = new GitHubRepoResponse();
        reposArray[0].setName("repo1");

        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(responseBody);
        when(objectMapper.readValue(responseBody, GitHubRepoResponse[].class)).thenReturn(reposArray);

        // When
        var result = gitHubApiClient.fetchRepos(username);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("repo1", result.get(0).getName());
    }

    @Test
    void testFetchRepos_EmptyList_ReturnsEmptyList() throws Exception {
        // Given
        String username = "octocat";
        String responseBody = "[]";
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(responseBody);
        when(objectMapper.readValue(responseBody, GitHubRepoResponse[].class)).thenReturn(new GitHubRepoResponse[0]);

        // When
        var result = gitHubApiClient.fetchRepos(username);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testSendRequest_ResponseTooLarge_ThrowsGitHubApiException() throws Exception {
        // Given
        String largeBody = "x".repeat(10485761); // Exceeds 10MB
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        when(httpResponse.body()).thenReturn(largeBody);

        // When & Then
        assertThrows(GitHubApiException.class, () -> {
            ReflectionTestUtils.invokeMethod(gitHubApiClient, "sendRequest", 
                    java.net.URI.create("https://api.github.com/users/test"));
        });
    }

    @Test
    void testSendRequest_NetworkError_ThrowsNetworkException() throws Exception {
        // Given
        when(httpClient.send(any(HttpRequest.class), any())).thenThrow(new IOException("Network error"));

        // When & Then
        assertThrows(NetworkException.class, () -> {
            ReflectionTestUtils.invokeMethod(gitHubApiClient, "sendRequest", 
                    java.net.URI.create("https://api.github.com/users/test"));
        });
    }

    @Test
    void testSendRequest_InterruptedException_ThrowsRuntimeException() throws Exception {
        // Given
        when(httpClient.send(any(HttpRequest.class), any())).thenThrow(new InterruptedException("Interrupted"));

        // When & Then
        assertThrows(RuntimeException.class, () -> {
            ReflectionTestUtils.invokeMethod(gitHubApiClient, "sendRequest", 
                    java.net.URI.create("https://api.github.com/users/test"));
        });
    }
}

