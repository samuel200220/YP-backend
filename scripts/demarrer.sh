#!/usr/bin/env bash
# Lance toute la plateforme en local (base, Redis, faux kernel, backend, frontend).
# Peut etre relance sans risque : ce qui tournait deja est d'abord arrete.
#   bash scripts/demarrer.sh            demarrer
#   bash scripts/arreter.sh             arreter
set -uo pipefail

backend="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
frontend="${FRONTEND_DIR:-$backend/../YP-Frontend}"
logs="/tmp/yowpainter-logs"
mkdir -p "$logs"

echec() { echo "ECHEC : $1"; [[ -n "${2:-}" ]] && tail -20 "$2"; exit 1; }

attendre() { # attendre <url> <secondes>
    local fin=$((SECONDS + $2))
    until [[ "$(curl -s -o /dev/null -w '%{http_code}' --max-time 90 "$1")" == 200 ]]; do
        ((SECONDS < fin)) || return 1
        sleep 2
    done
}

bash "$backend/scripts/arreter.sh" >/dev/null

echo "1/4  Base de donnees et Redis..."
# "docker start" reutilise les conteneurs existants (le Redis vient d'un autre projet).
for service in postgres:db redis:redis; do
    docker start "yowpainter_${service%:*}" >/dev/null 2>&1 \
        || (cd "$backend" && docker compose --env-file .env.local up -d "${service#*:}") \
        || echec "conteneur ${service%:*}"
done

echo "2/4  Faux kernel (port 8080)..."
(cd "$backend/kernel-stub" || exit 1; setsid nohup node server.js >"$logs/kernel.log" 2>&1 </dev/null &)
attendre http://localhost:8080/actuator/health 30 || attendre http://localhost:8080/health 5 \
    || grep -q listening "$logs/kernel.log" || echec "faux kernel" "$logs/kernel.log"

echo "3/4  Backend (port 8090), environ 1 minute..."
(cd "$backend" || exit 1; setsid nohup mvn clean spring-boot:run >"$logs/backend.log" 2>&1 </dev/null &)
attendre http://localhost:8090/api/public/knowledge/categories 240 || echec "backend" "$logs/backend.log"

echo "4/4  Frontend (port 3000)..."
(cd "$frontend" || exit 1; setsid nohup npm run dev >"$logs/frontend.log" 2>&1 </dev/null &)
for page in /fr /fr/atelier /fr/login /fr/register /fr/admin/login; do
    attendre "http://localhost:3000$page" 120 || echec "page $page" "$logs/frontend.log"
    echo "     OK $page"
done

echo
echo "Tout est pret : http://localhost:3000/fr/atelier"
echo "Admin         : http://localhost:3000/fr/admin/login"
echo "Journaux      : $logs"
echo "Arreter       : bash $backend/scripts/arreter.sh"
