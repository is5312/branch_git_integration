# GitHub Integration Service

A production-ready Spring Boot application that integrates with GitHub's REST API to fetch and format user data. Built with Java 21, leveraging virtual threads, comprehensive error handling, rate limiting, caching, and full observability.

## Table of Contents

- [Overview](#overview)
- [Application Structure](#application-structure)
- [Architecture](#architecture)
- [Design Principles](#design-principles)
- [Setup and Installation](#setup-and-installation)
- [Configuration](#configuration)
- [API Documentation](#api-documentation)
- [Testing](#testing)
  - [Unit Tests](#unit-tests)
  - [Integration Tests](#integration-tests)
  - [Performance Tests](#performance-tests)
- [Monitoring and Observability](#monitoring-and-observability)
- [Performance Characteristics](#performance-characteristics)
- [Troubleshooting](#troubleshooting)

## Overview

This service provides a RESTful API endpoint that aggregates user data from GitHub's API, combining user profile information with repository listings into a single, formatted response. The application is designed for high performance, reliability, and observability.

### Key Features

- ✅ **GitHub API Integration** - Fetches user and repository data from GitHub REST API
- ✅ **Rate Limiting** - Industry-standard token bucket algorithm (60 req/min default)
- ✅ **Caching** - Caffeine-based caching with 5-minute TTL
- ✅ **Retry Logic** - Exponential backoff for transient failures
- ✅ **Request Correlation** - End-to-end request tracing with correlation IDs
- ✅ **Health Checks** - Custom health indicators for external dependencies
- ✅ **Metrics & Observability** - Micrometer metrics with OpenTelemetry export
- ✅ **Virtual Threads** - Java 21 virtual threads for high concurrency
- ✅ **Comprehensive Testing** - Unit, integration, and performance tests
- ✅ **API Documentation** - OpenAPI/Swagger UI

## Application Structure

### Package Organization

**Base Package:** `com.branch.integration.github`

```
com.branch.integration.github
├── client/              # External API communication layer
│   └── GitHubApiClient.java
├── config/              # Spring configuration classes
│   ├── CacheConfig.java
│   ├── GitHubConfig.java
│   ├── OpenApiConfig.java
│   ├── RateLimitConfig.java
│   └── ThreadConfig.java
├── controller/          # REST API endpoints
│   └── UserController.java
├── dto/                 # Data transfer objects
│   ├── GitHubRepoResponse.java
│   ├── GitHubUserResponse.java
│   └── UserDataResponse.java
├── exception/           # Custom exception hierarchy
│   ├── GitHubApiException.java
│   ├── GitHubServerException.java
│   ├── GlobalExceptionHandler.java
│   ├── NetworkException.java
│   ├── RateLimitExceededException.java
│   ├── RequestInterruptedException.java
│   └── UserNotFoundException.java
├── filter/              # HTTP request/response filters
│   ├── CorrelationIdFilter.java
│   └── RateLimitingFilter.java
├── health/              # Health check indicators
│   └── GitHubApiHealthIndicator.java
├── service/             # Business logic layer
│   ├── GitHubService.java
│   └── GitHubServiceImpl.java
└── util/                # Utility classes
    └── InputSanitizer.java
```

### Directory Structure

```
branch_git_integration/
├── src/
│   ├── main/
│   │   ├── java/com/branch/integration/github/
│   │   └── resources/
│   │       ├── application.yml
│   │       └── logback-spring.xml
│   └── test/
│       ├── java/com/branch/integration/github/
│       ├── jmeter/              # Performance test plans
│       └── resources/
│           └── application-test.yml
├── build.gradle
├── settings.gradle
├── gradle.properties
└── README.md
```

## Architecture

### Layered Architecture

The application follows a **layered architecture** pattern with clear separation of concerns:

```
┌─────────────────────────────────────────┐
│         Controller Layer                │
│    (REST API, Request/Response)         │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│         Service Layer                   │
│    (Business Logic, Orchestration)      │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│         Client Layer                    │
│    (External API Communication)         │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│      GitHub REST API                    │
└─────────────────────────────────────────┘
```

### Request Flow

1. **HTTP Request** → `RateLimitingFilter` (rate limit check)
2. **CorrelationIdFilter** → Adds correlation ID to MDC
3. **UserController** → Validates input, delegates to service
4. **GitHubServiceImpl** → Checks cache, orchestrates API calls
5. **GitHubApiClient** → Makes HTTP requests to GitHub API
6. **Response** → Transforms data, returns formatted JSON
7. **GlobalExceptionHandler** → Handles exceptions, returns appropriate HTTP status

### Key Components

#### 1. Controller Layer (`controller/`)
- **UserController**: REST endpoint handler
  - Validates input via `InputSanitizer`
  - Delegates to service layer
  - Returns `UserDataResponse` DTO
  - Includes OpenAPI documentation

#### 2. Service Layer (`service/`)
- **GitHubService**: Interface defining business operations
- **GitHubServiceImpl**: Implementation with:
  - **Caching**: `@Cacheable` annotation for user data
  - **Parallel Execution**: Uses `CompletableFuture` with virtual threads
  - **Data Transformation**: Maps GitHub API responses to `UserDataResponse`
  - **Error Handling**: Converts exceptions to domain exceptions

#### 3. Client Layer (`client/`)
- **GitHubApiClient**: HTTP client for GitHub API
  - Uses Java 21 `HttpClient` with virtual threads
  - Implements retry logic with `@Retryable`
  - Handles URL encoding and response parsing
  - Validates response sizes

#### 4. Configuration Layer (`config/`)
- **CacheConfig**: Caffeine cache configuration
- **GitHubConfig**: HTTP client bean configuration
- **RateLimitConfig**: Resilience4j rate limiter setup
- **ThreadConfig**: Virtual thread executor configuration
- **OpenApiConfig**: Swagger/OpenAPI documentation setup

#### 5. Cross-Cutting Concerns

**Filters (`filter/`)**:
- **RateLimitingFilter**: HTTP-level rate limiting with industry-standard headers
- **CorrelationIdFilter**: Request correlation ID generation and MDC management

**Exception Handling (`exception/`)**:
- Custom exception hierarchy
- **GlobalExceptionHandler**: Centralized exception handling with proper HTTP status codes

**Health Checks (`health/`)**:
- **GitHubApiHealthIndicator**: Monitors GitHub API availability

## Design Principles

### 1. Separation of Concerns
- Clear boundaries between layers (Controller → Service → Client)
- Single Responsibility Principle applied throughout
- Dependency injection for loose coupling

### 2. Resilience Patterns
- **Retry Logic**: Exponential backoff for transient failures
- **Rate Limiting**: Token bucket algorithm to prevent overload
- **Circuit Breaker**: Ready for Resilience4j circuit breaker integration
- **Timeout Handling**: Configurable timeouts at multiple levels

### 3. Performance Optimization
- **Caching**: Reduces external API calls (5-minute TTL)
- **Virtual Threads**: Java 21 virtual threads for high concurrency
- **Parallel Execution**: User and repository data fetched concurrently
- **Connection Pooling**: HTTP client connection reuse

### 4. Observability
- **Metrics**: Micrometer metrics with percentiles
- **Logging**: Structured logging with correlation IDs
- **Health Checks**: Actuator health indicators
- **Tracing**: Correlation IDs for request tracing

### 5. Security & Validation
- **Input Sanitization**: Validates and sanitizes usernames
- **Response Size Limits**: Prevents DoS attacks
- **Rate Limiting**: Protects against abuse
- **Error Message Sanitization**: Prevents information leakage

### 6. Code Quality
- **Custom Exceptions**: Domain-specific exception hierarchy
- **DTOs**: Clear data transfer objects with proper serialization
- **Builder Pattern**: Lombok builders for DTOs
- **Comprehensive Testing**: Unit, integration, and performance tests

## Setup and Installation

### Prerequisites

- **Java 21** (JDK 21 or higher)
- **Gradle 8.5+** (or use included Gradle wrapper)
- **Git** (for cloning the repository)

### Installation Steps

1. **Clone the repository** (if applicable):
   ```bash
   git clone <repository-url>
   cd branch_git_integration
   ```

2. **Verify Java version**:
   ```bash
   java -version  # Should show Java 21
   ```

3. **Build the application**:
   ```bash
   ./gradlew build
   ```

4. **Run the application**:
   ```bash
   ./gradlew bootRun
   ```

   The application will start on `http://localhost:8080`

5. **Verify it's running**:
   ```bash
   curl http://localhost:8080/actuator/health
   ```

### Running as JAR

```bash
./gradlew bootJar
java -jar build/libs/github-integration-0.0.1-SNAPSHOT.jar
```

## Configuration

### Application Configuration (`application.yml`)

#### Server Configuration
```yaml
server:
  port: 8080

spring:
  application:
    name: github-integration
  threads:
    virtual:
      enabled: true  # Enable Java 21 virtual threads
```

#### GitHub API Configuration
```yaml
github:
  api:
    retry:
      max-attempts: 3      # Number of retry attempts
      delay: 1000          # Initial delay in milliseconds
      multiplier: 2.0      # Exponential backoff multiplier
    timeout:
      seconds: 10          # Request timeout
    max-response-size-bytes: 10485760  # 10MB max response size
```

#### Cache Configuration
```yaml
cache:
  user-data:
    ttl: 5        # Time-to-live in minutes
    max-size: 1000 # Maximum cache entries
```

#### Rate Limiting Configuration
```yaml
rate-limit:
  requests-per-minute: 60      # Requests allowed per window
  window-size-seconds: 60      # Time window size
  timeout-duration-seconds: 0  # Fail fast (no waiting)
```

#### Metrics Configuration
```yaml
management:
  endpoints:
    web:
      exposure:
        include: metrics,health
  metrics:
    export:
      otlp:
        url: ${OTLP_URL:http://localhost:4318/v1/metrics}
        enabled: ${OTLP_ENABLED:true}
```

### Environment Variables

- `OTLP_URL`: OpenTelemetry collector URL (default: `http://localhost:4318/v1/metrics`)
- `OTLP_ENABLED`: Enable/disable OTLP export (default: `true`)

### Profile-Specific Configuration

Use Spring profiles for environment-specific settings:

```bash
# Development
./gradlew bootRun --args='--spring.profiles.active=dev'

# Production
java -jar app.jar --spring.profiles.active=prod
```

## API Documentation

### Base URL
```
http://localhost:8080/api/v1
```

### Endpoints

#### Get User Data

**Endpoint:** `GET /api/v1/users/{username}`

**Description:** Fetches user profile and repository information from GitHub API.

**Path Parameters:**
- `username` (required): GitHub username (alphanumeric, hyphens, underscores only)

**Query Parameters:** None

**Request Headers:**
- `X-Correlation-ID` (optional): Request correlation ID for tracing
- `Accept: application/json`

**Response Headers:**
- `X-Correlation-ID`: Request correlation ID
- `X-RateLimit-Limit`: Rate limit (requests per window)
- `X-RateLimit-Remaining`: Remaining requests in current window
- `X-RateLimit-Reset`: Unix timestamp when limit resets

**Success Response (200 OK):**
```json
{
  "user_name": "octocat",
  "display_name": "The Octocat",
  "avatar": "https://avatars.githubusercontent.com/u/583231?v=4",
  "geo_location": "San Francisco",
  "email": null,
  "url": "https://api.github.com/users/octocat",
  "created_at": "Tue, 25 Jan 2011 18:44:36 GMT",
  "repos": [
    {
      "name": "boysenberry-repo-1",
      "url": "https://api.github.com/repos/octocat/boysenberry-repo-1"
    },
    {
      "name": "git-consortium",
      "url": "https://api.github.com/repos/octocat/git-consortium"
    }
  ]
}
```

**Error Responses:**

| Status Code | Description | Example |
|------------|-------------|---------|
| 400 | Invalid username format | Username contains invalid characters |
| 404 | User not found | GitHub user doesn't exist |
| 429 | Rate limit exceeded | Too many requests |
| 500 | Internal server error | Application error |
| 502 | Bad gateway | GitHub API error |
| 504 | Gateway timeout | Request timeout |

**Rate Limit Response (429):**
```json
{
  "error": "Rate limit exceeded",
  "message": "Too many requests. Please try again after 60 seconds.",
  "retryAfter": 60
}
```

### Interactive API Documentation

Swagger UI is available at:
```
http://localhost:8080/swagger-ui.html
```

OpenAPI specification:
```
http://localhost:8080/api-docs
```

## Testing

### Test Structure

```
src/test/
├── java/com/branch/integration/github/
│   ├── client/              # Client unit tests
│   ├── controller/          # Controller unit tests
│   ├── exception/           # Exception handler tests
│   ├── filter/              # Filter tests
│   ├── health/              # Health indicator tests
│   ├── integration/         # Integration tests
│   ├── service/             # Service unit tests
│   └── util/                # Utility tests
└── jmeter/                  # Performance test plans
```

### Unit Tests

Unit tests use **JUnit 5** and **Mockito** to test individual components in isolation.

#### Running Unit Tests

```bash
# Run all unit tests
./gradlew test

# Run specific test class
./gradlew test --tests "GitHubServiceImplTest"

# Run tests with coverage
./gradlew test jacocoTestReport
```

#### Test Examples

**Service Layer Test:**
```java
@ExtendWith(MockitoExtension.class)
class GitHubServiceImplTest {
    @Mock
    private GitHubApiClient apiClient;
    
    @InjectMocks
    private GitHubServiceImpl service;
    
    @Test
    void testGetUserData_Success() {
        // Test implementation
    }
}
```

**Controller Test:**
```java
@WebMvcTest(UserController.class)
class UserControllerTest {
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private GitHubService githubService;
    
    @Test
    void testGetUserData_ValidUsername_Returns200() throws Exception {
        // Test implementation
    }
}
```

### Integration Tests

Integration tests use **Spring Boot Test** with `@SpringBootTest` to test the full application stack.

#### Running Integration Tests

```bash
# Run all integration tests
./gradlew test --tests "*Integration*"

# Run specific integration test
./gradlew test --tests "GitHubIntegrationIT"
```

#### Integration Test Types

1. **API Integration Tests** (`GitHubIntegrationIT`)
   - Tests full request/response cycle
   - Validates JSON structure and field order
   - Tests correlation ID handling
   - Makes actual HTTP calls to GitHub API

2. **Cache Integration Tests** (`CacheIntegrationIT`)
   - Verifies cache storage and retrieval
   - Tests cache TTL behavior
   - Validates case-insensitive caching

3. **Health Indicator Tests** (`HealthIndicatorIT`)
   - Tests health endpoint responses
   - Validates GitHub API health check

4. **Metrics Integration Tests** (`MetricsIntegrationIT`)
   - Verifies metrics are exposed correctly
   - Tests custom metrics collection

#### Test Configuration

Integration tests use `application-test.yml` with:
- Shorter timeouts for faster execution
- Smaller cache size
- Disabled OTLP export
- Reduced logging

### Performance Tests

Performance tests use **Apache JMeter** to simulate load and measure performance.

#### JMeter Test Plans

Located in `src/test/jmeter/`:

1. **Load Test** (`github-integration-simple-test.jmx`)
   - Normal load testing
   - 5-10 concurrent users
   - 30-60 second duration

2. **Stress Test** (`github-integration-stress-test-fixed.jmx`)
   - High load testing
   - 20-50 concurrent users
   - 5+ minute duration

3. **Spike Test** (`github-integration-spike-test-fixed.jmx`)
   - Sudden load increase testing
   - Phase 1: 10 users (normal)
   - Phase 2: 50 users (spike)

#### Running Performance Tests

**Prerequisites:**
```bash
# Install JMeter (macOS)
brew install jmeter

# Verify installation
jmeter --version
```

**Using the Test Script:**
```bash
cd src/test/jmeter

# Run load test
./run-performance-tests.sh load

# Run stress test
./run-performance-tests.sh stress

# Run spike test
./run-performance-tests.sh spike
```

**Using JMeter Directly:**
```bash
# Load test
jmeter -n -t src/test/jmeter/github-integration-simple-test.jmx \
  -l results/load-test.jtl \
  -e -o results/load-report

# View report
open results/load-report/index.html
```

#### Performance Metrics

Tests measure:
- **Response Time**: Average, p50, p95, p99
- **Throughput**: Requests per second
- **Error Rate**: Percentage of failed requests
- **Resource Usage**: CPU, memory, thread utilization

#### Performance Targets

| Metric | Target | Acceptable | Critical |
|--------|--------|------------|----------|
| Average Response Time | < 500ms | < 1s | > 2s |
| p95 Response Time | < 1s | < 2s | > 5s |
| p99 Response Time | < 2s | < 5s | > 10s |
| Error Rate | < 0.1% | < 1% | > 5% |
| Throughput | > 100 req/s | > 50 req/s | < 20 req/s |

## Monitoring and Observability

### Health Checks

**Health Endpoint:**
```bash
curl http://localhost:8080/actuator/health
```

**Response:**
```json
{
  "status": "UP",
  "components": {
    "githubApi": {
      "status": "UP",
      "details": {
        "status": "GitHub API is reachable"
      }
    }
  }
}
```

### Metrics

**Metrics Endpoint:**
```bash
curl http://localhost:8080/actuator/metrics
```

**Key Metrics:**

- `http.server.requests` - HTTP request metrics
- `github.user.fetch` - User fetch endpoint timing
- `github.service.getUserData` - Service method timing
- `resilience4j.ratelimiter.calls` - Rate limiter metrics
- `cache.gets`, `cache.puts`, `cache.evictions` - Cache metrics

**View Specific Metric:**
```bash
curl http://localhost:8080/actuator/metrics/http.server.requests
```

### Logging

**Log Configuration:**
- Console: Colored output with correlation IDs
- File: `logs/github-integration.log` with rolling policy
- Pattern: Includes correlation IDs for tracing

**Log Levels:**
- Root: `INFO`
- Application: `DEBUG`
- External Libraries: `WARN`

**Correlation IDs:**
All log entries include `[correlationId]` for request tracing:
```
2026-01-02 14:30:45.123  INFO [abc123] --- [http-nio-8080-exec-1] c.b.i.g.controller.UserController : Received request for user data: octocat
```

### OpenTelemetry Integration

Metrics are exported to OpenTelemetry Collector (if enabled):
- OTLP endpoint: `http://localhost:4318/v1/metrics` (configurable)
- Exports: HTTP metrics, custom metrics, cache metrics
- Percentiles: p50, p90, p95, p99

## Performance Characteristics

### Caching Strategy

- **Cache Type**: Caffeine (in-memory)
- **TTL**: 5 minutes
- **Max Size**: 1000 entries
- **Key**: Username (lowercase)
- **Hit Rate**: Typically > 80% after warm-up

### Concurrency

- **Virtual Threads**: Enabled (Java 21)
- **Thread Pool**: Virtual thread executor
- **Parallel Execution**: User and repository data fetched concurrently
- **Connection Pooling**: HTTP client connection reuse

### Rate Limiting

- **Algorithm**: Token bucket
- **Default Limit**: 60 requests/minute
- **Window**: 60 seconds
- **Behavior**: Fail-fast (no queuing)

### Response Times

Typical response times (with cache):
- **Cache Hit**: < 10ms
- **Cache Miss**: 200-500ms (depending on GitHub API)
- **Error Responses**: < 50ms

## Troubleshooting

### Common Issues

#### 1. Application Won't Start

**Issue**: Port 8080 already in use

**Solution**:
```bash
# Change port in application.yml
server:
  port: 8081

# Or kill process using port 8080
lsof -ti:8080 | xargs kill -9
```

#### 2. Rate Limit Errors

**Issue**: Receiving 429 responses

**Solution**:
- Check rate limit configuration in `application.yml`
- Increase `rate-limit.requests-per-minute` if needed
- Implement client-side retry with exponential backoff

#### 3. GitHub API Errors

**Issue**: 502/504 errors from GitHub API

**Solution**:
- Check GitHub API status: https://www.githubstatus.com/
- Verify network connectivity
- Check retry configuration
- Review timeout settings

#### 4. Cache Not Working

**Issue**: Cache misses are high

**Solution**:
- Verify `@EnableCaching` is present
- Check cache configuration in `CacheConfig`
- Review cache TTL settings
- Monitor cache metrics via Actuator

#### 5. High Memory Usage

**Issue**: Application using too much memory

**Solution**:
- Reduce cache size: `cache.user-data.max-size`
- Check for memory leaks in logs
- Review JVM heap settings
- Monitor with `jstat -gc <pid>`

### Debug Mode

Enable debug logging:
```yaml
logging:
  level:
    com.branch.integration.github: DEBUG
```

### Getting Help

1. Check application logs: `logs/github-integration.log`
2. Review health endpoint: `/actuator/health`
3. Check metrics: `/actuator/metrics`
4. Review test results: `build/reports/tests/test/index.html`

## Development

### Building

```bash
# Clean build
./gradlew clean build

# Build without tests
./gradlew build -x test

# Build JAR
./gradlew bootJar
```

### Code Quality

```bash
# Run tests with coverage
./gradlew test jacocoTestReport

# View coverage report
open build/reports/jacoco/test/html/index.html
```

### IDE Setup

**IntelliJ IDEA:**
1. Import as Gradle project
2. Set JDK 21 as project SDK
3. Enable annotation processing for Lombok

**VS Code:**
1. Install Java Extension Pack
2. Set `java.configuration.runtimes` to JDK 21
3. Install Lombok extension


**Built with ❤️ using Spring Boot 3.2.0 and Java 21**
