#!/usr/bin/env bash
# Detiene los cinco proyectos Spring por puerto (no toca WildFly ni las bases de datos).
source "$(dirname "$0")/entorno.sh"
for p in "$PUERTO_WEB" "$PUERTO_GATEWAY" "$PUERTO_REPORTES" "$PUERTO_PEDIDOS" "$PUERTO_EUREKA"; do
  pid="$(lsof -ti tcp:"$p" -sTCP:LISTEN || true)"
  [ -n "$pid" ] && { echo "Deteniendo puerto $p (PID $pid)"; kill $pid; }
done
