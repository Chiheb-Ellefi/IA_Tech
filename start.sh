#!/bin/bash

# Ensure we are running the script from the project root directory
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Create a logs directory
mkdir -p logs

echo "=========================================================="
echo "🚀 Starting IA_Technology Stack (Monolithic Architecture)..."
echo "📂 Logs for each service will be saved in the /logs directory."
echo "🛑 Press [Ctrl+C] at any time to stop all services."
echo "=========================================================="

# Trap to kill all background child processes when the script is terminated
trap 'echo -e "\n🛑 Stopping all services..."; kill $(jobs -p) 2>/dev/null; exit' SIGINT SIGTERM EXIT

# 1. Core Service (Spring Boot)
echo "⏳ [1/3] Starting Core Service (Spring Boot)..."
cd "backend/infra/core-service"
# Kill any process running on port 8082
kill -9 $(lsof -t -i:8082) 2>/dev/null
mvn spring-boot:run > "$SCRIPT_DIR/logs/core-service.log" 2>&1 &
cd "$SCRIPT_DIR"

# 2. AI Service (Python FastAPI)
echo "⏳ [2/3] Starting AI Service (Python FastAPI)..."
cd "backend/infra/ai-service"
# Kill any process running on port 8085
kill -9 $(lsof -t -i:8085) 2>/dev/null

if [ ! -d "venv" ]; then
    echo "   Creating Python virtual environment..."
    python3 -m venv venv
fi

# Activate virtual environment
source venv/bin/activate
echo "   Installing AI Service dependencies..."
pip install -r requirements.txt > "$SCRIPT_DIR/logs/ai-service-install.log" 2>&1

echo "   Starting Uvicorn server..."
uvicorn main:app --host 0.0.0.0 --port 8085 > "$SCRIPT_DIR/logs/ai-service.log" 2>&1 &
deactivate
cd "$SCRIPT_DIR"

# 3. Frontend (Angular)
echo "⏳ [3/3] Starting Angular Frontend..."
cd "ia-technology-frontend"
# Kill any process running on port 4200
kill -9 $(lsof -t -i:4200) 2>/dev/null

echo "   Installing NPM dependencies..."
npm install > "$SCRIPT_DIR/logs/frontend-install.log" 2>&1

echo "   Starting Angular Dev Server..."
npm start > "$SCRIPT_DIR/logs/frontend.log" 2>&1 &
cd "$SCRIPT_DIR"

echo ""
echo "✅ ========================================================"
echo "All services are booting up in the background!"
echo "Check their progress by reading the logs:"
echo "   tail -f logs/core-service.log"
echo "   tail -f logs/ai-service.log"
echo "   tail -f logs/frontend.log"
echo ""
echo "🌐 The application will be available at: http://localhost:4200"
echo "⚠️  KEEP THIS TERMINAL OPEN to keep the system running."
echo "🛑 Press [Ctrl+C] in this terminal to gracefully stop everything."
echo "========================================================="

# Wait indefinitely until interrupted by user (Ctrl+C)
wait
