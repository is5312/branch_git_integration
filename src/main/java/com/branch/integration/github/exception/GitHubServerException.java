package com.branch.integration.github.exception;

public class GitHubServerException extends GitHubApiException {
    public GitHubServerException(int statusCode, String message) {
        super(statusCode, message);
    }
}
