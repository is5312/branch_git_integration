package com.branch.integration.github.service;

import com.branch.integration.github.client.GitHubApiClient;
import com.branch.integration.github.dto.GitHubRepoResponse;
import com.branch.integration.github.dto.GitHubUserResponse;
import com.branch.integration.github.dto.UserDataResponse;
import com.branch.integration.github.exception.GitHubApiException;
import com.branch.integration.github.exception.RequestInterruptedException;
import com.branch.integration.github.exception.UserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GitHubServiceImplTest {

    @Mock
    private GitHubApiClient gitHubApiClient;

    @Mock
    private Executor virtualThreadExecutor;

    @InjectMocks
    private GitHubServiceImpl gitHubService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(gitHubService, "timeoutSeconds", 10);
        // Use a synchronous executor for testing to avoid async complexity
        Executor syncExecutor = Runnable::run;
        ReflectionTestUtils.setField(gitHubService, "virtualThreadExecutor", syncExecutor);
    }

    @Test
    void testGetUserData_Success_ReturnsUserData() throws Exception {
        // Given
        String username = "octocat";
        GitHubUserResponse userResponse = createUserResponse();
        List<GitHubRepoResponse> reposResponse = createReposResponse();

        when(gitHubApiClient.fetchUser(username)).thenReturn(userResponse);
        when(gitHubApiClient.fetchRepos(username)).thenReturn(reposResponse);

        // When
        UserDataResponse result = gitHubService.getUserData(username);

        // Then
        assertNotNull(result);
        assertEquals("octocat", result.getUserName());
        assertEquals("The Octocat", result.getDisplayName());
        assertEquals("https://avatars.githubusercontent.com/u/583231?v=4", result.getAvatar());
        assertNotNull(result.getRepos());
        assertEquals(2, result.getRepos().size());
        // Verify API calls were made (with sync executor, they execute immediately)
        verify(gitHubApiClient, times(1)).fetchUser(username);
        verify(gitHubApiClient, times(1)).fetchRepos(username);
    }

    @Test
    void testGetUserData_UserNotFound_ThrowsUserNotFoundException() throws Exception {
        // Given
        String username = "nonexistent";
        when(gitHubApiClient.fetchUser(username)).thenReturn(null);
        when(gitHubApiClient.fetchRepos(username)).thenReturn(List.of());

        // When & Then
        assertThrows(UserNotFoundException.class, () -> {
            gitHubService.getUserData(username);
        });
    }

    @Test
    void testGetUserData_InvalidUsername_ThrowsIllegalArgumentException() {
        // Given
        String username = "";

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            gitHubService.getUserData(username);
        });
        // Input validation happens before API calls, so no API calls should be made
        verifyNoInteractions(gitHubApiClient);
    }

    @Test
    void testGetUserData_GitHubApiError_ThrowsGitHubApiException() {
        // Given
        String username = "octocat";
        when(gitHubApiClient.fetchUser(username)).thenThrow(new GitHubApiException(500, "Internal server error"));

        // When & Then
        assertThrows(GitHubApiException.class, () -> {
            gitHubService.getUserData(username);
        });
    }

    @Test
    void testGetUserData_NoRepos_ReturnsUserDataWithoutRepos() throws Exception {
        // Given
        String username = "octocat";
        GitHubUserResponse userResponse = createUserResponse();

        when(gitHubApiClient.fetchUser(username)).thenReturn(userResponse);
        when(gitHubApiClient.fetchRepos(username)).thenReturn(List.of());

        // When
        UserDataResponse result = gitHubService.getUserData(username);

        // Then
        assertNotNull(result);
        assertEquals("octocat", result.getUserName());
        assertTrue(result.getRepos() == null || result.getRepos().isEmpty());
    }

    @Test
    void testGetUserData_DateFormatting_FormatsDateCorrectly() throws Exception {
        // Given
        String username = "octocat";
        GitHubUserResponse userResponse = createUserResponse();
        userResponse.setCreatedAt("2011-01-25T18:44:36Z");

        when(gitHubApiClient.fetchUser(username)).thenReturn(userResponse);
        when(gitHubApiClient.fetchRepos(username)).thenReturn(List.of());

        // When
        UserDataResponse result = gitHubService.getUserData(username);

        // Then
        assertNotNull(result);
        assertNotNull(result.getCreatedAt());
        assertTrue(result.getCreatedAt().contains("Jan"));
    }

    @Test
    void testGetUserData_InvalidDate_ReturnsOriginalValue() throws Exception {
        // Given
        String username = "octocat";
        GitHubUserResponse userResponse = createUserResponse();
        userResponse.setCreatedAt("invalid-date");

        when(gitHubApiClient.fetchUser(username)).thenReturn(userResponse);
        when(gitHubApiClient.fetchRepos(username)).thenReturn(List.of());

        // When
        UserDataResponse result = gitHubService.getUserData(username);

        // Then
        assertNotNull(result);
        assertEquals("invalid-date", result.getCreatedAt());
    }

    private GitHubUserResponse createUserResponse() {
        GitHubUserResponse user = new GitHubUserResponse();
        user.setLogin("octocat");
        user.setName("The Octocat");
        user.setAvatarUrl("https://avatars.githubusercontent.com/u/583231?v=4");
        user.setLocation("San Francisco");
        user.setEmail(null);
        user.setUrl("https://api.github.com/users/octocat");
        user.setCreatedAt("2011-01-25T18:44:36Z");
        return user;
    }

    private List<GitHubRepoResponse> createReposResponse() {
        GitHubRepoResponse repo1 = new GitHubRepoResponse();
        repo1.setName("repo1");
        repo1.setUrl("https://api.github.com/repos/octocat/repo1");

        GitHubRepoResponse repo2 = new GitHubRepoResponse();
        repo2.setName("repo2");
        repo2.setUrl("https://api.github.com/repos/octocat/repo2");

        return List.of(repo1, repo2);
    }
}

