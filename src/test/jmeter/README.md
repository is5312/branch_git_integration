# JMeter Performance Tests

This directory contains JMeter test plans for performance testing the GitHub Integration API.

## Prerequisites

1. **Install JMeter** (version 5.6+ recommended)
   ```bash
   # macOS
   brew install jmeter
   
   # Or download from: https://jmeter.apache.org/download_jmeter.cgi
   ```

2. **Install JMeter Plugins** (optional, for enhanced reporting)
   ```bash
   # Download JMeter Plugins Manager
   wget https://jmeter-plugins.org/get/ -O jmeter-plugins-manager.jar
   # Place in JMETER_HOME/lib/ext/
   ```

3. **Start the Application**
   ```bash
   ./gradlew bootRun
   # Application should be running on http://localhost:8080
   ```

## Test Plans

### 1. Load Test (`github-integration-load-test.jmx`)
**Purpose**: Normal load testing with moderate concurrent users

**Configuration**:
- Default: 10 threads, 10s ramp-up, 60s duration
- Customizable via command-line parameters

**Run**:
```bash
jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
  -l results/load-test-results.jtl \
  -e -o results/load-test-report \
  -Jthreads=10 \
  -JrampUp=10 \
  -Jduration=60 \
  -JbaseUrl=http://localhost:8080 \
  -Jusername=octocat
```

**Metrics to Monitor**:
- Response time (p50, p95, p99)
- Throughput (requests/second)
- Error rate
- CPU and memory usage

### 2. Stress Test (`github-integration-stress-test.jmx`)
**Purpose**: Test system limits under high load

**Configuration**:
- Default: 50 threads, 30s ramp-up, 300s duration
- Uses CSV file with multiple usernames

**Run**:
```bash
jmeter -n -t src/test/jmeter/github-integration-stress-test.jmx \
  -l results/stress-test-results.jtl \
  -e -o results/stress-test-report \
  -Jthreads=50 \
  -JrampUp=30 \
  -Jduration=300 \
  -JbaseUrl=http://localhost:8080
```

**Metrics to Monitor**:
- Maximum concurrent users supported
- System degradation points
- Memory leaks
- Connection pool exhaustion

### 3. Spike Test (`github-integration-spike-test.jmx`)
**Purpose**: Test system behavior under sudden load spikes

**Configuration**:
- Phase 1: 10 threads for 60s (normal load)
- Phase 2: 100 threads for 120s (spike, starts after 60s delay)

**Run**:
```bash
jmeter -n -t src/test/jmeter/github-integration-spike-test.jmx \
  -l results/spike-test-results.jtl \
  -e -o results/spike-test-report \
  -JbaseUrl=http://localhost:8080
```

**Metrics to Monitor**:
- Recovery time after spike
- Error rate during spike
- System stability

## Running Tests

### GUI Mode (Interactive)
```bash
jmeter -t src/test/jmeter/github-integration-load-test.jmx
```

### Non-GUI Mode (CI/CD)
```bash
jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
  -l results/results.jtl \
  -e -o results/html-report
```

### With Custom Parameters
```bash
jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
  -l results/results.jtl \
  -e -o results/html-report \
  -Jthreads=20 \
  -JrampUp=20 \
  -Jduration=120 \
  -JbaseUrl=http://localhost:8080 \
  -Jusername=octocat
```

## Test Scenarios

### Scenario 1: Baseline Performance
- **Threads**: 5
- **Ramp-up**: 5 seconds
- **Duration**: 60 seconds
- **Goal**: Establish baseline response times

### Scenario 2: Normal Load
- **Threads**: 10-20
- **Ramp-up**: 10 seconds
- **Duration**: 5 minutes
- **Goal**: Test under expected production load

### Scenario 3: Peak Load
- **Threads**: 50-100
- **Ramp-up**: 30 seconds
- **Duration**: 10 minutes
- **Goal**: Test system capacity

### Scenario 4: Endurance Test
- **Threads**: 20
- **Ramp-up**: 10 seconds
- **Duration**: 1 hour
- **Goal**: Test for memory leaks and stability

## Performance Metrics

### Key Metrics to Monitor

1. **Response Time**
   - Average response time
   - Median (p50)
   - 95th percentile (p95)
   - 99th percentile (p99)
   - Maximum response time

2. **Throughput**
   - Requests per second
   - Successful requests per second
   - Failed requests per second

3. **Error Rate**
   - Percentage of failed requests
   - Error types (4xx, 5xx, timeouts)

4. **System Resources**
   - CPU usage
   - Memory usage
   - Thread pool utilization
   - Cache hit/miss ratio

### Performance Targets

| Metric | Target | Acceptable | Critical |
|--------|--------|------------|---------|
| Average Response Time | < 500ms | < 1s | > 2s |
| p95 Response Time | < 1s | < 2s | > 5s |
| p99 Response Time | < 2s | < 5s | > 10s |
| Error Rate | < 0.1% | < 1% | > 5% |
| Throughput | > 100 req/s | > 50 req/s | < 20 req/s |

## Analyzing Results

### View HTML Report
```bash
# Open the generated HTML report
open results/html-report/index.html
```

### Key Reports to Review

1. **Summary Report**: Overview of all requests
2. **Aggregate Report**: Statistics by endpoint
3. **Response Times Over Time**: Performance trends
4. **Error Report**: Failed requests analysis

### JMeter Results File Analysis
```bash
# Convert JTL to CSV for analysis
jmeter -g results/results.jtl -o results/csv-report -f csv
```

## Best Practices

1. **Warm-up Period**: Run tests for at least 1-2 minutes before collecting metrics
2. **Gradual Ramp-up**: Increase load gradually to identify breaking points
3. **Monitor System Resources**: Use `jstat`, `jmap`, or APM tools during tests
4. **Test Cache Behavior**: Clear cache between test runs for accurate results
5. **Isolate Testing**: Run tests in isolated environment to avoid interference
6. **Multiple Runs**: Run each test scenario multiple times for consistency

## Troubleshooting

### Common Issues

1. **Out of Memory**
   - Increase JMeter heap size: `JVM_ARGS="-Xms1g -Xmx4g" jmeter ...`

2. **Connection Refused**
   - Verify application is running
   - Check firewall settings
   - Verify port 8080 is accessible

3. **High Error Rate**
   - Check application logs
   - Verify GitHub API rate limits
   - Check system resources

4. **Slow Response Times**
   - Monitor database connections
   - Check cache hit rates
   - Review external API response times

## CI/CD Integration

### GitHub Actions Example
```yaml
- name: Run Performance Tests
  run: |
    jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
      -l results/performance-results.jtl \
      -e -o results/performance-report \
      -JbaseUrl=http://localhost:8080
```

### Jenkins Pipeline Example
```groovy
stage('Performance Test') {
    steps {
        sh '''
            jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
              -l results/performance-results.jtl \
              -e -o results/performance-report
        '''
        publishHTML([
            reportDir: 'results/performance-report',
            reportFiles: 'index.html',
            reportName: 'Performance Test Report'
        ])
    }
}
```

## Additional Resources

- [JMeter Documentation](https://jmeter.apache.org/usermanual/)
- [JMeter Best Practices](https://jmeter.apache.org/usermanual/best-practices.html)
- [Performance Testing Guide](https://jmeter.apache.org/usermanual/test_plan.html)

