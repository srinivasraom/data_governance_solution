#!/bin/bash
set -e

echo "=========================================="
echo "Stopping Hospital Patient Registration System"
echo "=========================================="
echo ""

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Get the script directory
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Determine docker compose command
get_docker_compose_cmd() {
    if docker compose version >/dev/null 2>&1; then
        echo "docker compose"
    elif command -v docker-compose >/dev/null 2>&1; then
        echo "docker-compose"
    else
        echo ""
    fi
}
DOCKER_COMPOSE=$(get_docker_compose_cmd)

# Step 1: Stop frontend
echo -e "${YELLOW}Step 1: Stopping frontend...${NC}"
if [ -f ".frontend.pid" ]; then
    FRONTEND_PID=$(cat .frontend.pid)
    if kill -0 "$FRONTEND_PID" 2>/dev/null; then
        kill "$FRONTEND_PID" 2>/dev/null || true
        echo -e "Frontend stopped: ${GREEN}OK${NC}"
    else
        echo -e "Frontend was not running: ${YELLOW}SKIPPED${NC}"
    fi
    rm -f .frontend.pid
else
    echo -e "No frontend PID file found: ${YELLOW}SKIPPED${NC}"
fi

# Step 2: Stop backend
echo -e "${YELLOW}Step 2: Stopping backend...${NC}"
if [ -f ".backend.pid" ]; then
    BACKEND_PID=$(cat .backend.pid)
    if kill -0 "$BACKEND_PID" 2>/dev/null; then
        kill "$BACKEND_PID" 2>/dev/null || true
        # Wait for graceful shutdown
        sleep 2
        # Force kill if still running
        if kill -0 "$BACKEND_PID" 2>/dev/null; then
            kill -9 "$BACKEND_PID" 2>/dev/null || true
        fi
        echo -e "Backend stopped: ${GREEN}OK${NC}"
    else
        echo -e "Backend was not running: ${YELLOW}SKIPPED${NC}"
    fi
    rm -f .backend.pid
else
    echo -e "No backend PID file found: ${YELLOW}SKIPPED${NC}"
fi

# Also try to stop any lingering Java processes for the project
pkill -f "spring-boot:run" 2>/dev/null || true
pkill -f "patient-registration" 2>/dev/null || true

# Step 3: Stop infrastructure services
echo -e "${YELLOW}Step 3: Stopping infrastructure services...${NC}"
if [ -n "$DOCKER_COMPOSE" ]; then
    $DOCKER_COMPOSE down 2>/dev/null || true
fi
echo -e "Infrastructure stopped: ${GREEN}OK${NC}"

echo ""
echo "=========================================="
echo -e "${GREEN}System stopped successfully!${NC}"
echo "=========================================="
echo ""
