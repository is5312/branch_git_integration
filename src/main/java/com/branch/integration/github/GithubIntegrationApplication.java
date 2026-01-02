package com.branch.integration.github;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.retry.annotation.EnableRetry;

@SpringBootApplication
@EnableRetry
@EnableCaching
public class GithubIntegrationApplication {

    public static void main(String[] args) {
        SpringApplication.run(GithubIntegrationApplication.class, args);
    }

}

