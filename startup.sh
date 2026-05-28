#!/bin/bash

# Ensure we are running the script from the project root directory
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Create a logs directory
mkdir -p logs

echo "=========================================================="
echo "🚀 Starting IA_Technology Stack..."
echo "📂 Logs for each service will be saved in the /logs directory."
echo "🛑 Press [Ctrl+C] at any time to stop all services."
echo "=========================================================="

# Trap to kill all background child processes when the script is terminated
# (Fixed the segmentation fault issue by only killing active background jobs instead of using 'kill 0')
trap 'echo -e "\n🛑 Stopping all services..."; kill $(jobs -p) 2>/dev/null; exit' SIGINT SIGTERM EXIT

# 1. Config Server (Disabled for now)
# echo "⏳ [1/7] Starting Config Server..."
# cd "backend/infra/Config Server"
# ./mvnw spring-boot:run > "$SCRIPT_DIR/logs/config-server.log" 2>&1 &
# cd "$SCRIPT_DIR"
# echo "   Waiting 15 seconds for Config Server to initialize..."
# sleep 15

# 2. Eureka Server (Disabled for now)
# echo "⏳ [2/7] Starting Eureka Server (Service Registry)..."
# cd "backend/infra/eureka-server/Service Registry"
# ./mvnw spring-boot:run > "$SCRIPT_DIR/logs/eureka-server.log" 2>&1 &
# cd "$SCRIPT_DIR"
# echo "   Waiting 15 seconds for Eureka to initialize..."
# sleep 15

# 3. API Gateway (Disabled for now)
# echo "⏳ [3/7] Starting API Gateway..."
# cd "backend/infra/api-gateway/Gateway"
# ./mvnw spring-boot:run > "$SCRIPT_DIR/logs/api-gateway.log" 2>&1 &
# cd "$SCRIPT_DIR"
# echo "   Waiting 10 seconds for API Gateway to initialize..."
# sleep 10

# 4. Auth Service (Disabled for now)
# echo "⏳ [4/7] Starting Authentication Service..."
# cd "backend/infra/auth-service/Authentication-Service"
# ./mvnw spring-boot:run > "$SCRIPT_DIR/logs/auth-service.log" 2>&1 &
# cd "$SCRIPT_DIR"

# 5. Core Service
echo "⏳ [5/7] Starting Core Service..."
cd "backend/infra/core-service"
mvn spring-boot:run > "$SCRIPT_DIR/logs/core-service.log" 2>&1 &
cd "$SCRIPT_DIR"

# 6. AI Service
echo "⏳ [6/7] Starting AI Service (Python FastAPI)..."
cd "backend/infra/ai-service"
if [ ! -d "venv" ]; then
    echo "   Creating Python virtual environment..."
    python3 -m venv venv
fi
source venv/bin/activate
pip install -r requirements.txt > "$SCRIPT_DIR/logs/ai-service-install.log" 2>&1
uvicorn main:app --host 0.0.0.0 --port 8085 > "$SCRIPT_DIR/logs/ai-service.log" 2>&1 &
deactivate
cd "$SCRIPT_DIR"

# 7. Frontend
echo "⏳ [7/7] Starting Angular Frontend..."
cd "ia-technology-frontend"
npm install > "$SCRIPT_DIR/logs/frontend-install.log" 2>&1
npm start > "$SCRIPT_DIR/logs/frontend.log" 2>&1 &
cd "$SCRIPT_DIR"

echo ""
echo "✅ ========================================================"
echo "All services are booting up in the background!"
echo "Check their progress by reading the logs, for example:"
echo "   tail -f logs/core-service.log"
echo "   tail -f logs/frontend.log"
echo ""
echo "⚠️  KEEP THIS TERMINAL OPEN to keep the system running."
echo "🛑 Press [Ctrl+C] in this terminal to gracefully stop everything."
echo "========================================================="

# Wait indefinitely until interrupted by user (Ctrl+C)
wait
