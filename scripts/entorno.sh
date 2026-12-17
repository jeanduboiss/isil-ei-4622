#!/usr/bin/env bash
# Variables comunes de los scripts. Se carga con: source scripts/entorno.sh
# No contiene secretos: las contraseñas de laboratorio vienen de los application.properties
# o de las variables de entorno DB_PASSWORD, PEDIDOS_OPERADOR_PASSWORD, etc.
RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")/.." && pwd)"
LOGS="${LOGS:-$RAIZ/logs}"
mkdir -p "$LOGS"

# Java 21 (en macOS con Homebrew: brew install openjdk@21)
if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '"21'; then
  if command -v /usr/libexec/java_home >/dev/null 2>&1; then
    JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
  fi
fi
export JAVA_HOME
[ -n "$JAVA_HOME" ] && export PATH="$JAVA_HOME/bin:$PATH"

# Puertos de referencia del enunciado
PUERTO_EUREKA=8761
PUERTO_GATEWAY=18080
PUERTO_INVENTARIO=8082
PUERTO_REPORTES=8083
PUERTO_PEDIDOS=8085
PUERTO_WEB=8081
