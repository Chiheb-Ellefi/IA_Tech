#!/bin/bash
# Quick end-to-end check of a running stack. Usage: ./smoke-test.sh
API=http://localhost:8082; AI=http://localhost:8085; WEB=http://localhost:4200
ADMIN_EMAIL=${ADMIN_EMAIL:-admin@iatech.com}; ADMIN_PASSWORD=${ADMIN_PASSWORD:-Admin123!}
ok=0; ko=0
check() { # name, condition-exit-code
  if [ "$2" -eq 0 ]; then echo "  ✅ $1"; ok=$((ok+1)); else echo "  ❌ $1"; ko=$((ko+1)); fi; }
code() { curl -s -o /dev/null -w "%{http_code}" "$@"; }

echo "Core service"
check "public publications (200)"          $([ "$(code $API/api/public/publications)" = 200 ] && echo 0 || echo 1)
check "protected route without token (401)" $([ "$(code $API/api/user/profile)" = 401 ] && echo 0 || echo 1)
check "unknown publication (404, not 500)"  $([ "$(code $API/api/public/publications/999999)" = 404 ] && echo 0 || echo 1)
TOKEN=$(curl -s -X POST $API/api/v1/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
check "admin login returns a JWT"           $([ -n "$TOKEN" ] && echo 0 || echo 1)
check "bad password gives 401"              $([ "$(code -X POST $API/api/v1/auth/login -H 'Content-Type: application/json' -d '{"email":"x@x.com","password":"nope123"}')" = 401 ] && echo 0 || echo 1)
check "admin can list users (200)"          $([ "$(code $API/api/admin/users -H "Authorization: Bearer $TOKEN")" = 200 ] && echo 0 || echo 1)

echo "Socle & données (membres, CIN, événements)"
check "public stats (200)"                  $([ "$(code $API/api/public/stats)" = 200 ] && echo 0 || echo 1)
check "etablissements (200)"                $([ "$(code $API/api/public/etablissements)" = 200 ] && echo 0 || echo 1)
check "doctorants / masteriens (200)"       $([ "$(code $API/api/public/doctorants)" = 200 ] && [ "$(code $API/api/public/masteriens)" = 200 ] && echo 0 || echo 1)
check "evenements (200)"                    $([ "$(code $API/api/public/evenements)" = 200 ] && echo 0 || echo 1)
check "directeur: 200 or 204 (never an error)" $(c=$(code $API/api/public/directeur); [ "$c" = 200 ] || [ "$c" = 204 ] && echo 0 || echo 1)
check "CIN never leaks in the public API"   $(! curl -s $API/api/public/chercheurs $API/api/public/doctorants $API/api/public/masteriens | grep -qi '"cin' && echo 0 || echo 1)
check "admin members list (200)"            $([ "$(code $API/api/admin/membres -H "Authorization: Bearer $TOKEN")" = 200 ] && echo 0 || echo 1)
check "admin members refused without token (401)" $([ "$(code $API/api/admin/membres)" = 401 ] && echo 0 || echo 1)
check "import rejects unknown type (400)"   $([ "$(code -X POST $API/api/admin/import/xyz -H "Authorization: Bearer $TOKEN" -F file=@smoke-test.sh)" = 400 ] && echo 0 || echo 1)
if [ -f tools/import_rapport/sample/membres.csv ]; then
  R=$(curl -s -X POST $API/api/admin/import/membres -H "Authorization: Bearer $TOKEN" -F file=@tools/import_rapport/sample/membres.csv)
  check "import sample membres.csv (no errors)" $(echo "$R" | grep -q '"erreurs":\[\]' && echo 0 || echo 1)
  R2=$(curl -s -X POST $API/api/admin/import/membres -H "Authorization: Bearer $TOKEN" -F file=@tools/import_rapport/sample/membres.csv)
  check "re-import is idempotent (0 created)"  $(echo "$R2" | grep -q '"crees":0' && echo 0 || echo 1)
fi

echo "AI service"
check "health"                              $([ "$(code $AI/health)" = 200 ] && echo 0 || echo 1)
check "sync refused without token (401)"    $([ "$(code -X POST $AI/ai/sync)" = 401 ] && echo 0 || echo 1)
curl -s -X POST $AI/ai/sync -H "Authorization: Bearer $TOKEN" >/dev/null
check "search endpoint (200)"               $([ "$(code "$AI/ai/search?q=learning")" = 200 ] && echo 0 || echo 1)
PUB_COUNT=$(curl -s $API/api/public/publications | python3 -c "import sys,json; print(len(json.load(sys.stdin)))" 2>/dev/null || echo 0)
FIRST=$(curl -s $API/api/public/publications | sed -n 's/.*"id":\([0-9]*\).*/\1/p' | head -1)
if [ -n "$FIRST" ] && [ "${PUB_COUNT:-0}" -ge 2 ]; then
  R=$(curl -s $AI/ai/recommend/$FIRST)
  check "recommend/$FIRST returns ids"      $(echo "$R" | grep -q '"recommendedIds":\["' && echo 0 || echo 1)
fi

echo "Frontend"
check "Angular dev server (200)"            $([ "$(code $WEB)" = 200 ] && echo 0 || echo 1)

echo; echo "Passed: $ok  Failed: $ko"; [ $ko -eq 0 ]
