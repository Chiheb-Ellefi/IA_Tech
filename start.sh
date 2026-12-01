#!/bin/bash
# Starts the whole IA_Technology monolith: PostgreSQL (docker) + Spring Boot + AI service + Angular.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"
mkdir -p logs

PORTS="8082 8085 8086 4200"
free_ports() {
  for p in $PORTS; do
    if command -v fuser >/dev/null 2>&1; then fuser -k -n tcp "$p" >/dev/null 2>&1
    elif command -v lsof >/dev/null 2>&1; then kill -9 $(lsof -t -i:"$p") 2>/dev/null
    fi
  done
}
stop_all() { echo -e "\n🛑 Stopping all services..."; kill $(jobs -p) 2>/dev/null; free_ports; exit; }
trap stop_all SIGINT SIGTERM

need() { command -v "$1" >/dev/null 2>&1 || { echo "❌ '$1' is required but not installed. $2"; exit 1; }; }
need java    "Install JDK 17+."
need mvn     "Install Maven 3.9+."
need python3 "Install Python 3.9+."
need npm     "Install Node.js 18+."

echo "=========================================================="
echo "🚀 Starting IA_Technology (monolith)   Ctrl+C stops everything"
echo "=========================================================="
free_ports

# ── 0. PostgreSQL ──────────────────────────────────────────────
db_up() { (exec 3<>/dev/tcp/127.0.0.1/5432) 2>/dev/null; }
if ! db_up; then
  if command -v docker >/dev/null 2>&1; then
    echo "🐘 Starting PostgreSQL with docker compose..."
    docker compose up -d db >/dev/null 2>&1 || docker-compose up -d db >/dev/null 2>&1
    for _ in $(seq 1 30); do db_up && break; sleep 1; done
  fi
fi
if ! db_up; then
  echo "❌ PostgreSQL is not reachable on localhost:5432."
  echo "   Start it with 'docker compose up -d db', or create a local database:"
  echo "   database iatech_core, user postgres, password password (see application.yml)."
  exit 1
fi
echo "✅ PostgreSQL is up"

# ── 1. Core service (Spring Boot) ─────────────────────────────
echo "⏳ [1/3] Core Service (Spring Boot) -> logs/core-service.log"
( cd backend/infra/core-service && mvn -q spring-boot:run > "$SCRIPT_DIR/logs/core-service.log" 2>&1 ) &

# ── 2. AI service (FastAPI) ───────────────────────────────────
echo "⏳ [2/3] AI Service (FastAPI) -> logs/ai-service.log (first run downloads ~90MB model)"
(
  cd backend/infra/ai-service
  [ -d venv ] || python3 -m venv venv
  [ -f .env ] || { [ -f .env.example ] && cp .env.example .env; }
  venv/bin/pip install -r requirements.txt > "$SCRIPT_DIR/logs/ai-service-install.log" 2>&1
  exec venv/bin/uvicorn main:app --host 0.0.0.0 --port 8085 > "$SCRIPT_DIR/logs/ai-service.log" 2>&1
) &

# ── 2bis. Moteur de recherche documentaire (FastAPI + SQLite, local) ──
echo "⏳ Search Service -> logs/search-service.log"
(
  cd backend/infra/search-service
  [ -d venv ] || python3 -m venv venv
  venv/bin/pip install -r requirements.txt > "$SCRIPT_DIR/logs/search-service-install.log" 2>&1
  # RS-19/RS-20 : recherche sémantique et hybride si un modèle est choisi, par exemple
  #   export SEMANTIC_MODEL=intfloat/multilingual-e5-small   (téléchargé au premier démarrage, ~470 Mo)
  if [ -n "${SEMANTIC_MODEL:-}" ]; then
    venv/bin/pip install sentence-transformers numpy >> "$SCRIPT_DIR/logs/search-service-install.log" 2>&1
  fi
  # RS-01 : antivirus au dépôt dès que ClamAV est installé (ANTIVIRUS_CMD reste prioritaire).
  if [ -z "${ANTIVIRUS_CMD:-}" ] && command -v clamscan > /dev/null; then
    export ANTIVIRUS_CMD="clamscan --no-summary"
  fi
  echo "Antivirus : ${ANTIVIRUS_CMD:-DÉSACTIVÉ (installer clamav)}" > "$SCRIPT_DIR/logs/antivirus.log"
  exec venv/bin/uvicorn app.server:app --host 0.0.0.0 --port 8086 > "$SCRIPT_DIR/logs/search-service.log" 2>&1
) &

# ── 3. Frontend (Angular) ─────────────────────────────────────
echo "⏳ [3/3] Angular Frontend -> logs/frontend.log"
(
  cd ia-technology-frontend
  [ -d node_modules ] || npm install > "$SCRIPT_DIR/logs/frontend-install.log" 2>&1
  exec npm start > "$SCRIPT_DIR/logs/frontend.log" 2>&1
) &

cat <<MSG

✅ Services are booting (the first start can take a few minutes).
   Frontend : http://localhost:4200
   API docs : http://localhost:8082/swagger-ui.html
   AI docs  : http://localhost:8085/docs
   Search   : http://localhost:8086/docs

   Default accounts (change in application.yml / env vars):
     admin       admin@iatech.com       / Admin123!
     moderateur  moderateur@iatech.com  / Moderateur123!

   Watch progress:  tail -f logs/core-service.log logs/ai-service.log
   Verify when up:  ./smoke-test.sh
   Keep this terminal open. Ctrl+C stops everything.
MSG
wait
