#!/usr/bin/env bash
# Libere les ports 3000 (frontend), 8090 (backend) et 8080 (faux kernel).
# La base et Redis restent allumes : un backend lance a la main en a besoin.
#   bash scripts/arreter.sh          liberer les ports
#   bash scripts/arreter.sh --tout   arreter aussi la base et Redis (donnees conservees)
frontend="${FRONTEND_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../../YP-Frontend" 2>/dev/null && pwd)}"

occupes() { fuser 3000/tcp 8090/tcp 8080/tcp >/dev/null 2>&1; }

# Arret demande poliment d'abord : un arret brutal laisse un etat a moitie ecrit dans .next/dev,
# et le demarrage suivant du frontend repond alors 404 sur certaines pages.
for port in 3000 8090 8080; do fuser -k -TERM "$port/tcp" >/dev/null 2>&1; done
for _ in {1..15}; do occupes || break; sleep 1; done
if occupes; then
    for port in 3000 8090 8080; do fuser -k -KILL "$port/tcp" >/dev/null 2>&1; done
    for _ in {1..15}; do occupes || break; sleep 1; done
fi

# Frontend arrete : on repart d'un etat propre au prochain demarrage.
[[ -n "$frontend" ]] && ! fuser 3000/tcp >/dev/null 2>&1 && rm -rf "$frontend/.next/dev"

if [[ "${1:-}" == "--tout" ]]; then
    docker stop yowpainter_postgres yowpainter_redis >/dev/null 2>&1
    echo "Plateforme arretee (base et Redis compris)."
else
    echo "Ports 3000, 8080 et 8090 liberes (base et Redis laisses allumes)."
fi
