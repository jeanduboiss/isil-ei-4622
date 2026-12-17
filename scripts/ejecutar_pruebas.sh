#!/usr/bin/env bash
# Ejecuta mvn test en los proyectos Spring modificados y resume los resultados.
set -uo pipefail
source "$(dirname "$0")/entorno.sh"
for p in pedidos-service pedidos-reportes-service pedidos-web-client api-gateway; do
  echo "== mvn test en $p"
  (cd "$RAIZ/$p" && mvn -q test > "$LOGS/test-$p.log" 2>&1) && echo "  BUILD SUCCESS" || echo "  BUILD FAILURE (ver $LOGS/test-$p.log)"
done
python3 "$RAIZ/scripts/resumen_surefire.py"
