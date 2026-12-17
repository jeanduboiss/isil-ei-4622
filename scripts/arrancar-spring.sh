#!/usr/bin/env bash
# Compila y arranca los cinco proyectos Spring en segundo plano, en el orden sugerido:
#   Eureka -> Pedidos y Reportes -> Gateway -> Web
# Requisitos previos: MySQL con pedidosdb (database/mysql/*.sql) e Inventario en WildFly (8082).
set -euo pipefail
source "$(dirname "$0")/entorno.sh"

esperar() { # esperar <nombre> <url> [intentos]
  local n=0
  until curl -fs -o /dev/null "$2"; do
    n=$((n+1)); [ "$n" -ge "${3:-60}" ] && { echo "  $1 no respondió en $2"; return 1; }
    sleep 2
  done
  echo "  $1 listo"
}

arrancar() { # arrancar <carpeta> <jar|war> <puerto> <url-de-salud>
  local dir="$RAIZ/$1"
  echo "== $1"
  (cd "$dir" && mvn -q -DskipTests package)
  local artefacto; artefacto="$(ls "$dir"/target/*.$2 | grep -v original | head -1)"
  nohup java -jar "$artefacto" > "$LOGS/$1.log" 2>&1 &
  echo $! > "$LOGS/$1.pid"
  esperar "$1" "$4"
}

arrancar discovery-server jar "$PUERTO_EUREKA" "http://localhost:$PUERTO_EUREKA/actuator/health"
arrancar pedidos-service jar "$PUERTO_PEDIDOS" "http://localhost:$PUERTO_PEDIDOS/actuator/health"
arrancar pedidos-reportes-service jar "$PUERTO_REPORTES" "http://localhost:$PUERTO_REPORTES/pedidos-reportes-service/actuator/health"
arrancar api-gateway jar "$PUERTO_GATEWAY" "http://localhost:$PUERTO_GATEWAY/actuator/health"
if [ "${SOLO_BACKEND:-0}" != "1" ]; then
  arrancar pedidos-web-client war "$PUERTO_WEB" "http://localhost:$PUERTO_WEB/sistema-pedidos/actuator/health"
fi
echo "Eureka: http://localhost:$PUERTO_EUREKA"
