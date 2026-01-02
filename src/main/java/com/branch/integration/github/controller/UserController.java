package com.branch.integration.github.controller;

import com.branch.integration.github.dto.UserDataResponse;
import com.branch.integration.github.service.GitHubService;
import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Users", description = "GitHub user data integration API")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);
    private final GitHubService githubService;

    public UserController(GitHubService githubService) {
        this.githubService = githubService;
    }

    @GetMapping("/users/{username}")
    @Timed(value = "github.user.fetch", description = "Get user data from GitHub API")
    @Operation(
            summary = "Get GitHub user data",
            description = "Fetches user information and repositories from GitHub API for the specified username"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "User data retrieved successfully",
                    content = @Content(schema = @Schema(implementation = UserDataResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid username format",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "429",
                    description = "Rate limit exceeded - Too many requests",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Internal server error",
                    content = @Content
            )
    })
    public ResponseEntity<UserDataResponse> getUserData(
            @Parameter(description = "GitHub username", required = true, example = "octocat")
            @PathVariable String username) {
        String correlationId = MDC.get("correlationId");
        logger.debug("Received request for user data: {} [correlationId: {}]", username, correlationId);
        UserDataResponse userData = githubService.getUserData(username);
        logger.debug("Successfully returned user data for: {} [correlationId: {}]", username, correlationId);
        return ResponseEntity.ok(userData);
    }
}

