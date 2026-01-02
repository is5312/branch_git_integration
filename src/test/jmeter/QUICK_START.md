# JMeter Performance Tests - Quick Start

## Prerequisites

1. **Install JMeter**
   ```bash
   # macOS
   brew install jmeter
   
   # Verify installation
   jmeter --version
   ```

2. **Start the Application**
   ```bash
   ./gradlew bootRun
   # Wait for application to start (check http://localhost:8080/actuator/health)
   ```

## Quick Run

### Option 1: Using the Script (Easiest)

```bash
# Default load test (10 users, 60 seconds)
./src/test/jmeter/run-performance-tests.sh load

# Custom load test
./src/test/jmeter/run-performance-tests.sh load 20 10 120 octocat

# Stress test
./src/test/jmeter/run-performance-tests.sh stress

# Spike test
./src/test/jmeter/run-performance-tests.sh spike
```

### Option 2: Using JMeter Directly

```bash
# Load test
jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
  -l results/load-test.jtl \
  -e -o results/load-test-report \
  -JbaseUrl=http://localhost:8080

# View results
open results/load-test-report/index.html
```

## Test Plans Overview

| Test Plan | Purpose | Default Config |
|-----------|---------|----------------|
| `github-integration-load-test.jmx` | Normal load testing | 10 users, 60s |
| `github-integration-stress-test.jmx` | System limits testing | 50 users, 5min |
| `github-integration-spike-test.jmx` | Sudden load spike | 10→100 users |

## What Gets Tested

- ✅ Response times (avg, p95, p99)
- ✅ Throughput (requests/second)
- ✅ Error rates
- ✅ Cache effectiveness
- ✅ Correlation ID handling
- ✅ System stability under load

## Viewing Results

After running tests, open the HTML report:

```bash
open results/*-report-*/index.html
```

## Common Issues

**Application not running:**
```bash
# Check if app is running
curl http://localhost:8080/actuator/health

# Start if not running
./gradlew bootRun
```

**JMeter not found:**
```bash
# Install JMeter
brew install jmeter

# Or add to PATH
export PATH=$PATH:/path/to/jmeter/bin
```

**Out of memory:**
```bash
# Increase JMeter heap
export JVM_ARGS="-Xms1g -Xmx4g"
jmeter ...
```

## Next Steps

- Read [README.md](README.md) for detailed documentation
- Read [PERFORMANCE_TESTING.md](../../PERFORMANCE_TESTING.md) for comprehensive guide
- Customize test plans in JMeter GUI: `jmeter -t src/test/jmeter/github-integration-load-test.jmx`

