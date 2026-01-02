#!/bin/bash

# Performance Test Runner Script
# Usage: ./run-performance-tests.sh [test-type] [options]

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Default values
BASE_URL="${BASE_URL:-http://localhost:8080}"
RESULTS_DIR="results"
TEST_TYPE="${1:-load}"

# Create results directory
mkdir -p "$RESULTS_DIR"

# Function to check if application is running
check_application() {
    echo -e "${YELLOW}Checking if application is running on $BASE_URL...${NC}"
    if curl -s -f "$BASE_URL/actuator/health" > /dev/null 2>&1; then
        echo -e "${GREEN}✓ Application is running${NC}"
        return 0
    else
        echo -e "${RED}✗ Application is not running on $BASE_URL${NC}"
        echo "Please start the application first: ./gradlew bootRun"
        return 1
    fi
}

# Function to run load test
run_load_test() {
    local threads="${2:-10}"
    local rampUp="${3:-10}"
    local duration="${4:-60}"
    local username="${5:-octocat}"
    
    echo -e "${GREEN}Running Load Test...${NC}"
    echo "Configuration:"
    echo "  Threads: $threads"
    echo "  Ramp-up: ${rampUp}s"
    echo "  Duration: ${duration}s"
    echo "  Username: $username"
    echo ""
    
    jmeter -n -t src/test/jmeter/github-integration-load-test.jmx \
        -l "$RESULTS_DIR/load-test-$(date +%Y%m%d-%H%M%S).jtl" \
        -e -o "$RESULTS_DIR/load-test-report-$(date +%Y%m%d-%H%M%S)" \
        -Jthreads="$threads" \
        -JrampUp="$rampUp" \
        -Jduration="$duration" \
        -JbaseUrl="$BASE_URL" \
        -Jusername="$username"
    
    echo -e "${GREEN}Load test completed!${NC}"
    echo "Results: $RESULTS_DIR/load-test-report-$(date +%Y%m%d-%H%M%S)/index.html"
}

# Function to run stress test
run_stress_test() {
    local threads="${2:-50}"
    local rampUp="${3:-30}"
    local duration="${4:-300}"
    
    echo -e "${GREEN}Running Stress Test...${NC}"
    echo "Configuration:"
    echo "  Threads: $threads"
    echo "  Ramp-up: ${rampUp}s"
    echo "  Duration: ${duration}s"
    echo ""
    
    jmeter -n -t src/test/jmeter/github-integration-stress-test.jmx \
        -l "$RESULTS_DIR/stress-test-$(date +%Y%m%d-%H%M%S).jtl" \
        -e -o "$RESULTS_DIR/stress-test-report-$(date +%Y%m%d-%H%M%S)" \
        -Jthreads="$threads" \
        -JrampUp="$rampUp" \
        -Jduration="$duration" \
        -JbaseUrl="$BASE_URL"
    
    echo -e "${GREEN}Stress test completed!${NC}"
    echo "Results: $RESULTS_DIR/stress-test-report-$(date +%Y%m%d-%H%M%S)/index.html"
}

# Function to run spike test
run_spike_test() {
    echo -e "${GREEN}Running Spike Test...${NC}"
    echo "Configuration:"
    echo "  Phase 1: 10 threads for 60s (normal load)"
    echo "  Phase 2: 100 threads for 120s (spike)"
    echo ""
    
    jmeter -n -t src/test/jmeter/github-integration-spike-test.jmx \
        -l "$RESULTS_DIR/spike-test-$(date +%Y%m%d-%H%M%S).jtl" \
        -e -o "$RESULTS_DIR/spike-test-report-$(date +%Y%m%d-%H%M%S)" \
        -JbaseUrl="$BASE_URL"
    
    echo -e "${GREEN}Spike test completed!${NC}"
    echo "Results: $RESULTS_DIR/spike-test-report-$(date +%Y%m%d-%H%M%S)/index.html"
}

# Function to show usage
show_usage() {
    echo "Usage: $0 [test-type] [options]"
    echo ""
    echo "Test Types:"
    echo "  load     - Run load test (default)"
    echo "  stress   - Run stress test"
    echo "  spike    - Run spike test"
    echo ""
    echo "Options for load test:"
    echo "  $0 load [threads] [rampUp] [duration] [username]"
    echo "  Example: $0 load 20 10 120 octocat"
    echo ""
    echo "Options for stress test:"
    echo "  $0 stress [threads] [rampUp] [duration]"
    echo "  Example: $0 stress 50 30 300"
    echo ""
    echo "Environment Variables:"
    echo "  BASE_URL - Application base URL (default: http://localhost:8080)"
    echo ""
    echo "Examples:"
    echo "  $0 load                    # Default load test"
    echo "  $0 load 20 10 120          # Custom load test"
    echo "  $0 stress                  # Default stress test"
    echo "  $0 spike                   # Spike test"
}

# Main execution
main() {
    # Check if JMeter is installed
    if ! command -v jmeter &> /dev/null; then
        echo -e "${RED}JMeter is not installed or not in PATH${NC}"
        echo "Install JMeter: brew install jmeter"
        exit 1
    fi
    
    # Check if application is running
    if ! check_application; then
        exit 1
    fi
    
    # Run appropriate test
    case "$TEST_TYPE" in
        load)
            run_load_test "$@"
            ;;
        stress)
            run_stress_test "$@"
            ;;
        spike)
            run_spike_test "$@"
            ;;
        help|--help|-h)
            show_usage
            ;;
        *)
            echo -e "${RED}Unknown test type: $TEST_TYPE${NC}"
            show_usage
            exit 1
            ;;
    esac
}

main "$@"

