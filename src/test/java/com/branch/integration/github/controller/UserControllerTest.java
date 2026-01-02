package com.branch.integration.github.controller;

import com.branch.integration.github.dto.UserDataResponse;
import com.branch.integration.github.exception.GitHubApiException;
import com.branch.integration.github.exception.UserNotFoundException;
import com.branch.integration.github.service.GitHubService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private GitHubService githubService;

    @InjectMocks
    private UserController userController;

    @BeforeEach
    void setUp() {
        MDC.clear();
    }

    @Test
    void testGetUserData_Success_ReturnsOk() {
        // Given
        String username = "octocat";
        UserDataResponse expectedResponse = UserDataResponse.builder()
                .userName("octocat")
                .displayName("The Octocat")
                .avatar("https://avatars.githubusercontent.com/u/583231?v=4")
                .build();

        when(githubService.getUserData(username)).thenReturn(expectedResponse);

        // When
        ResponseEntity<UserDataResponse> response = userController.getUserData(username);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expectedResponse, response.getBody());
        verify(githubService, times(1)).getUserData(username);
    }

    @Test
    void testGetUserData_UserNotFound_ThrowsUserNotFoundException() {
        // Given
        String username = "nonexistent";
        when(githubService.getUserData(username)).thenThrow(new UserNotFoundException(username));

        // When & Then
        assertThrows(UserNotFoundException.class, () -> {
            userController.getUserData(username);
        });
        verify(githubService, times(1)).getUserData(username);
    }

    @Test
    void testGetUserData_InvalidUsername_ThrowsIllegalArgumentException() {
        // Given
        String username = "";
        when(githubService.getUserData(username)).thenThrow(new IllegalArgumentException("Username cannot be null or empty"));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            userController.getUserData(username);
        });
        verify(githubService, times(1)).getUserData(username);
    }

    @Test
    void testGetUserData_GitHubApiError_ThrowsGitHubApiException() {
        // Given
        String username = "octocat";
        when(githubService.getUserData(username)).thenThrow(new GitHubApiException(500, "Internal server error"));

        // When & Then
        assertThrows(GitHubApiException.class, () -> {
            userController.getUserData(username);
        });
        verify(githubService, times(1)).getUserData(username);
    }

    @Test
    void testGetUserData_WithRepos_ReturnsCompleteResponse() {
        // Given
        String username = "octocat";
        UserDataResponse.RepoInfo repo1 = UserDataResponse.RepoInfo.builder()
                .name("repo1")
                .url("https://api.github.com/repos/octocat/repo1")
                .build();
        UserDataResponse expectedResponse = UserDataResponse.builder()
                .userName("octocat")
                .displayName("The Octocat")
                .repos(List.of(repo1))
                .build();

        when(githubService.getUserData(username)).thenReturn(expectedResponse);

        // When
        ResponseEntity<UserDataResponse> response = userController.getUserData(username);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("octocat", response.getBody().getUserName());
        assertNotNull(response.getBody().getRepos());
        assertEquals(1, response.getBody().getRepos().size());
    }
}

