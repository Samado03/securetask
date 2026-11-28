#!/usr/bin/env bash
# =====================================================================
# Démonstration de l'API SecureTask + génération de trafic pour Grafana.
# Usage : ./scripts/demo.sh [URL_API] [URL_GESTION]
#   ex.  ./scripts/demo.sh http://localhost:8080 http://localhost:8080
# Nécessite : curl (et jq de préférence pour l'affichage)
# =====================================================================
set -euo pipefail

API="${1:-http://localhost:8080}"
USER_NAME="demo$RANDOM"
PASSWORD="DemoPassw0rd2026"
JSON='Content-Type: application/json'

pretty() { if command -v jq >/dev/null 2>&1; then jq .; else cat; echo; fi; }
extract_token() { sed -E 's/.*"accessToken":"([^"]+)".*/\1/'; }

echo "== 1. Inscription de $USER_NAME"
curl -s -X POST "$API/api/auth/register" -H "$JSON" \
  -d "{\"username\":\"$USER_NAME\",\"email\":\"$USER_NAME@example.com\",\"password\":\"$PASSWORD\"}" | pretty

echo "== 2. Connexion (récupération du JWT)"
TOKEN=$(curl -s -X POST "$API/api/auth/login" -H "$JSON" \
  -d "{\"username\":\"$USER_NAME\",\"password\":\"$PASSWORD\"}" | extract_token)
echo "Jeton : ${TOKEN:0:40}..."
AUTH="Authorization: Bearer $TOKEN"

echo "== 3. Création de tâches"
for t in "Configurer SonarCloud" "Scanner l'image avec Trivy" "Lancer OWASP ZAP" "Préparer la soutenance"; do
  curl -s -X POST "$API/api/tasks" -H "$AUTH" -H "$JSON" \
    -d "{\"title\":\"$t\",\"priority\":\"HIGH\",\"dueDate\":\"2026-12-15\"}" > /dev/null
done
curl -s "$API/api/tasks?size=10" -H "$AUTH" | pretty

echo "== 4. Accès sans jeton (attendu : 401)"
curl -s -o /dev/null -w "HTTP %{http_code}\n" "$API/api/tasks"

echo "== 5. Accès admin avec un compte USER (attendu : 403)"
curl -s -o /dev/null -w "HTTP %{http_code}\n" "$API/api/admin/users" -H "$AUTH"

echo "== 6. Simulation d'attaque par force brute (attendu : 401 x5 puis 429)"
for i in 1 2 3 4 5 6; do
  curl -s -o /dev/null -w "tentative $i -> HTTP %{http_code}\n" -X POST "$API/api/auth/login" -H "$JSON" \
    -d "{\"username\":\"$USER_NAME\",\"password\":\"MauvaisMotDePasse1\"}"
done

echo "== 7. Trafic de fond pendant 30 s (pour remplir les graphiques Grafana)"
END=$((SECONDS + ${DEMO_SECONDS:-30}))
while [ $SECONDS -lt $END ]; do
  curl -s -o /dev/null "$API/" ; curl -s -o /dev/null "$API/api/tasks" ; curl -s -o /dev/null "$API/api/tasks/999999" -H "$AUTH"
done
echo "Terminé. Ouvrez Grafana : http://localhost:3000 (dashboard 'SecureTask - DevSecOps')"
