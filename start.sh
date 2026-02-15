#!/bin/bash
set -e

echo "=========================================="
echo "Hospital Patient Registration System"
echo "=========================================="
echo ""
echo "Starting all services..."
echo ""

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Get the script directory
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Function to check if a command exists
command_exists() {
    command -v "$1" >/dev/null 2>&1
}

# Determine docker compose command (new 'docker compose' vs legacy 'docker-compose')
get_docker_compose_cmd() {
    if docker compose version >/dev/null 2>&1; then
        echo "docker compose"
    elif command_exists docker-compose; then
        echo "docker-compose"
    else
        echo ""
    fi
}

DOCKER_COMPOSE=$(get_docker_compose_cmd)
if [ -z "$DOCKER_COMPOSE" ]; then
    echo -e "${RED}Error: Docker Compose is not installed${NC}"
    echo "Please install Docker Desktop or docker-compose"
    exit 1
fi

# Function to wait for a service to be ready
wait_for_service() {
    local host=$1
    local port=$2
    local service=$3
    local max_attempts=30
    local attempt=0

    echo -n "Waiting for $service to be ready..."
    while ! nc -z "$host" "$port" >/dev/null 2>&1; do
        attempt=$((attempt + 1))
        if [ $attempt -ge $max_attempts ]; then
            echo -e " ${RED}FAILED${NC}"
            echo "Error: $service did not become ready in time"
            exit 1
        fi
        echo -n "."
        sleep 1
    done
    echo -e " ${GREEN}READY${NC}"
}

# Step 1: Start infrastructure services
echo -e "${YELLOW}Step 1: Starting infrastructure services (PostgreSQL, OPA)...${NC}"
$DOCKER_COMPOSE up -d postgres opa

# Step 2: Wait for services to be ready
echo ""
echo -e "${YELLOW}Step 2: Waiting for services to be ready...${NC}"
wait_for_service localhost 5434 "PostgreSQL"
wait_for_service localhost 8181 "OPA"

# Step 3: Verify OPA health
echo ""
echo -e "${YELLOW}Step 3: Verifying OPA health...${NC}"
if curl -s http://localhost:8181/health | grep -q "{}"; then
    echo -e "OPA health check: ${GREEN}PASSED${NC}"
else
    echo -e "OPA health check: ${YELLOW}WARNING${NC} (OPA may not have policies loaded)"
fi

# Step 4: Start backend
echo ""
echo -e "${YELLOW}Step 4: Starting Spring Boot backend...${NC}"
cd backend
if [ -f ".env" ]; then
    export $(cat .env | grep -v '^#' | xargs)
fi
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx512m" &
BACKEND_PID=$!
echo $BACKEND_PID > "$SCRIPT_DIR/.backend.pid"
cd "$SCRIPT_DIR"

# Wait for backend to be ready
wait_for_service localhost 8096 "Backend"

# Step 5: Start frontend
echo ""
echo -e "${YELLOW}Step 5: Starting React frontend...${NC}"
cd frontend
npm install --silent
npm run dev &
FRONTEND_PID=$!
echo $FRONTEND_PID > "$SCRIPT_DIR/.frontend.pid"
cd "$SCRIPT_DIR"

# Wait a moment for frontend to start
sleep 3

echo ""
echo "=========================================="
echo -e "${GREEN}System started successfully!${NC}"
echo "=========================================="
echo ""
echo "Service URLs:"
echo "  - Frontend:    http://localhost:3096"
echo "  - Backend API: http://localhost:8096/api"
echo "  - API Docs:    http://localhost:8096/api/docs.html"
echo "  - Swagger UI:  http://localhost:8096/api/swagger-ui.html"
echo "  - Scalar:      http://localhost:8096/api/scalar.html"
echo "  - Redoc:       http://localhost:8096/api/redoc.html"
echo "  - OPA:         http://localhost:8181"
echo ""
echo "Default credentials:"
echo "  - Username: admin"
echo "  - Password: admin123"
echo ""
echo "To stop all services, run: ./stop.sh"
echo ""
