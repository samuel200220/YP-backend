#!/usr/bin/env bash
# Lance le backend dans CE terminal (Ctrl+C pour l'arreter).
# Demarre d'abord la base, Redis et le faux kernel, et libere le port 8090 s'il est deja pris.
set -uo pipefail
backend="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

docker start yowpainter_postgres yowpainter_redis >/dev/null || exit 1
until docker exec yowpainter_postgres pg_isready -q; do sleep 1; done

if ! fuser 8080/tcp >/dev/null 2>&1; then
    mkdir -p /tmp/yowpainter-logs
    (cd "$backend/kernel-stub" || exit 1; setsid nohup node server.js >/tmp/yowpainter-logs/kernel.log 2>&1 </dev/null &)
    echo "Faux kernel demarre (port 8080)."
fi

if fuser 8090/tcp >/dev/null 2>&1; then
    echo "Un backend tourne deja sur le port 8090 : je l'arrete."
    fuser -k 8090/tcp >/dev/null 2>&1
    while fuser 8090/tcp >/dev/null 2>&1; do sleep 1; done
fi

cd "$backend" && exec mvn spring-boot:run
