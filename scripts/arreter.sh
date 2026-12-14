#!/usr/bin/env bash
# Arrete le frontend, le backend, le faux kernel, puis la base et Redis (donnees conservees).
for port in 3000 8090 8080; do
    fuser -k "$port/tcp" >/dev/null 2>&1
done
for _ in {1..30}; do
    fuser 3000/tcp 8090/tcp 8080/tcp >/dev/null 2>&1 || break
    sleep 1
done
docker stop yowpainter_postgres yowpainter_redis >/dev/null 2>&1
echo "Plateforme arretee."
