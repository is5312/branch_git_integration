package com.branch.integration.github.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.Executor;

@Configuration
@EnableRetry
public class GitHubConfig {

    @Value("${github.api.timeout.seconds:10}")
    private int timeoutSeconds;

    @Bean
    public HttpClient gitHubHttpClient(@Qualifier("virtualThreadExecutor") Executor virtualThreadExecutor) {
        return HttpClient.newBuilder()
                .executor(virtualThreadExecutor)
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }
}
