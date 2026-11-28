#!/bin/bash
# Frees the ports used by the stack (use if start.sh was killed without cleaning up).
for p in 8082 8085 4200; do
  if command -v fuser >/dev/null 2>&1; then fuser -k -n tcp "$p" >/dev/null 2>&1
  elif command -v lsof >/dev/null 2>&1; then kill -9 $(lsof -t -i:"$p") 2>/dev/null; fi
done
echo "Stopped services on ports 8082, 8085, 4200 (database container left running: 'docker compose down' to stop it)."
