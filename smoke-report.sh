#!/bin/bash
# Recette end-to-end du module Rapport d'Activité (Binôme B).
# Usage: ./smoke-report.sh [out|sample]
set -u

API=${API:-http://localhost:8082}
ADMIN_EMAIL=${ADMIN_EMAIL:-admin@iatech.com}
ADMIN_PASSWORD=${ADMIN_PASSWORD:-Admin123!}
MOD_EMAIL=${MOD_EMAIL:-moderateur@iatech.com}
MOD_PASSWORD=${MOD_PASSWORD:-Moderateur123!}
DATA_SRC=${1:-out}
CSV_DIR="tools/import_rapport/$DATA_SRC"
[ -d "$CSV_DIR" ] || CSV_DIR="tools/import_rapport/sample"

ok=0; ko=0
check() {
  if [ "$2" -eq 0 ]; then echo "  ✅ $1"; ok=$((ok+1)); else echo "  ❌ $1"; ko=$((ko+1)); fi
}
code() { curl -s -o /dev/null -w "%{http_code}" "$@"; }

echo "=== 1. Authentification & contrôle d'accès ==="
ADMIN_TOKEN=$(curl -s -X POST "$API/api/v1/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" | python3 -c "import sys,json; print(json.load(sys.stdin).get('token',''))")
check "Admin login retourne un JWT" $([ -n "$ADMIN_TOKEN" ] && echo 0 || echo 1)

MOD_TOKEN=$(curl -s -X POST "$API/api/v1/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$MOD_EMAIL\",\"password\":\"$MOD_PASSWORD\"}" | python3 -c "import sys,json; print(json.load(sys.stdin).get('token',''))")
check "Modérateur login retourne un JWT" $([ -n "$MOD_TOKEN" ] && echo 0 || echo 1)

check "Sans token → 401 sur /api/admin/report/2025/summary" \
  $([ "$(code "$API/api/admin/report/2025/summary")" = 401 ] && echo 0 || echo 1)
check "Non-admin (MODERATEUR) → 403 sur /api/admin/report/2025/summary" \
  $([ "$(code -H "Authorization: Bearer $MOD_TOKEN" "$API/api/admin/report/2025/summary")" = 403 ] && echo 0 || echo 1)
check "Non-admin (MODERATEUR) → 403 sur POST /generate" \
  $([ "$(code -X POST -H "Authorization: Bearer $MOD_TOKEN" "$API/api/admin/report/2025/generate?format=docx")" = 403 ] && echo 0 || echo 1)

echo ""
echo "=== 2. Import CSV ($CSV_DIR) ==="
if [ -d "$CSV_DIR" ]; then
  for pair in "membres:membres.csv" "publications:publications.csv" "theses:theses.csv" "masters:masters_soutenus.csv" "evenements:evenements.csv" "conventions:conventions.csv" "projets:projets.csv"; do
    ep="${pair%%:*}"; f="${pair##*:}"
    if [ -f "$CSV_DIR/$f" ]; then
      HTTP=$(curl -s -o /tmp/imp_out.json -w "%{http_code}" -H "Authorization: Bearer $ADMIN_TOKEN" \
        -F "file=@$CSV_DIR/$f" "$API/api/admin/import/$ep")
      check "Import $f (HTTP 200)" $([ "$HTTP" = 200 ] && echo 0 || echo 1)
    fi
  done
fi

echo ""
echo "=== 3. Récapitulatif 2025 (/summary) & Recette ==="
SUMMARY_JSON=$(curl -s -H "Authorization: Bearer $ADMIN_TOKEN" "$API/api/admin/report/2025/summary")
echo "$SUMMARY_JSON" > /tmp/summary_2025.json
if [ "$DATA_SRC" = "out" ] && [ -d "tools/import_rapport/out" ]; then
  python3 - <<'PY'
import json
d = json.load(open('/tmp/summary_2025.json'))
expected = {
    'corpsA': 12, 'corpsB': 30, 'doctorants': 27, 'masteriens': 15, 'cadres': 15,
    'ouvrages': 0, 'articlesEtChapitres': 3, 'brevets': 0, 'obtentionsVegetales': 0,
    'habilitations': 0, 'thesesSoutenues': 7, 'mastersSoutenus': 14,
    'seminaires': 1, 'conventionsSocioEco': 5
}
diffs = []
for k, v in expected.items():
    if d.get(k) != v:
        diffs.append(f"{k}: got={d.get(k)} expected={v}")
assert not diffs, "Écarts recette: " + ", ".join(diffs)
print("  ✅ Recette 2025 conforme (14/14 compteurs exacts ; impactées défaut WOS =", d.get('publicationsImpactees'), ")")
PY
  check "Comparaison recette 2025 (docs/B_spec.md)" $?
else
  check "Summary 2025 retourne rubriques" $(echo "$SUMMARY_JSON" | grep -q '"rubriques"' && echo 0 || echo 1)
fi

echo ""
echo "=== 4. Preview withoutCin=false ==="
PREVIEW_NO_CIN=$(curl -s -H "Authorization: Bearer $ADMIN_TOKEN" "$API/api/admin/report/2025/preview?withCin=false")
check "Preview sans CIN ne contient aucun numéro CIN (8 chiffres) dans le tableau Corps A" $(
  echo "$PREVIEW_NO_CIN" | python3 -c "
import sys, json
d = json.load(sys.stdin)
t = d['sections'][3]['tableaux'][0]
cins = [r.get('N° CIN') for r in t['lignes'] if r.get('N° CIN')]
sys.exit(0 if len(cins) == 0 else 1)
" && echo 0 || echo 1)

echo ""
echo "=== 5. Génération DOCX provisoire & PDF + vérification SHA-256 ==="
GEN_DOCX=$(curl -s -w "\n%{http_code}" -X POST -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API/api/admin/report/2025/generate?format=docx&final=false&withCin=false")
DOCX_CODE=$(echo "$GEN_DOCX" | tail -1)
DOCX_BODY=$(echo "$GEN_DOCX" | sed '$d')
check "POST /generate?format=docx&final=false&withCin=false (201)" $([ "$DOCX_CODE" = 201 ] && echo 0 || echo 1)

DOCX_ID=$(echo "$DOCX_BODY" | python3 -c "import sys,json; print(json.load(sys.stdin).get('id',''))")
DOCX_SHA=$(echo "$DOCX_BODY" | python3 -c "import sys,json; print(json.load(sys.stdin).get('sha256',''))")
DOCX_NAME=$(echo "$DOCX_BODY" | python3 -c "import sys,json; print(json.load(sys.stdin).get('nomFichier',''))")
check "Nom fichier conforme (LIMTIC_Rapport_activite_2025_v*_provisoire.docx)" \
  $(echo "$DOCX_NAME" | grep -qE '^LIMTIC_Rapport_activite_2025_v[0-9]+_provisoire\.docx$' && echo 0 || echo 1)

DL_CODE=$(curl -s -o /tmp/rapport_2025_test.docx -w "%{http_code}" -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API/api/admin/report/files/$DOCX_ID/download?format=docx")
check "Téléchargement DOCX (200)" $([ "$DL_CODE" = 200 ] && echo 0 || echo 1)

ACTUAL_SHA=$(sha256sum /tmp/rapport_2025_test.docx | awk '{print $1}')
check "SHA-256 téléchargement DOCX == SHA-256 enregistré ($ACTUAL_SHA)" $([ "$ACTUAL_SHA" = "$DOCX_SHA" ] && echo 0 || echo 1)

GEN_PDF=$(curl -s -w "\n%{http_code}" -X POST -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API/api/admin/report/2025/generate?format=pdf&final=false&withCin=false")
PDF_CODE=$(echo "$GEN_PDF" | tail -1)
PDF_BODY=$(echo "$GEN_PDF" | sed '$d')
check "POST /generate?format=pdf&final=false&withCin=false (201)" $([ "$PDF_CODE" = 201 ] && echo 0 || echo 1)

PDF_ID=$(echo "$PDF_BODY" | python3 -c "import sys,json; print(json.load(sys.stdin).get('id',''))")
PDF_SHA=$(echo "$PDF_BODY" | python3 -c "import sys,json; print(json.load(sys.stdin).get('sha256',''))")
DL_PDF_CODE=$(curl -s -o /tmp/rapport_2025_test.pdf -w "%{http_code}" -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API/api/admin/report/files/$PDF_ID/download?format=pdf")
check "Téléchargement PDF (200)" $([ "$DL_PDF_CODE" = 200 ] && echo 0 || echo 1)
ACTUAL_PDF_SHA=$(sha256sum /tmp/rapport_2025_test.pdf | awk '{print $1}')
check "SHA-256 téléchargement PDF == SHA-256 enregistré" $([ "$ACTUAL_PDF_SHA" = "$PDF_SHA" ] && echo 0 || echo 1)

check "Export CSV tableau corps_a (200)" \
  $([ "$(code -H "Authorization: Bearer $ADMIN_TOKEN" "$API/api/admin/report/2025/tables/corps_a.csv")" = 200 ] && echo 0 || echo 1)

echo ""
echo "Passed: $ok  Failed: $ko"
[ "$ko" -eq 0 ]
