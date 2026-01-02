package com.branch.integration.github.service;

import com.branch.integration.github.dto.UserDataResponse;

public interface GitHubService {
    /**
     * Fetch user data from GitHub API.
     *
     * @param username The GitHub username
     * @return UserDataResponse containing user details and repositories
     */
    UserDataResponse getUserData(String username);
}
