#!/usr/bin/env bash
# Demostración integrada para el video (pausa en cada paso; avanza con Enter).
# Requiere la solución en marcha. No usa datos reales: reinicia las tablas de prueba al inicio.
set -uo pipefail
source "$(dirname "$0")/entorno.sh"
G="${BASE_GATEWAY:-http://localhost:18080}"
MYSQL_CMD="${MYSQL_CMD:-mysql -u root}"
CONT="${MSSQL_CONT:-ei-sqlserver}"

paso() { echo; echo "──────── $1"; read -r -p "(Enter para ejecutar) " _; }
sql_stock() { docker exec "$CONT" /opt/mssql-tools18/bin/sqlcmd -S localhost -U inventario_app -P 'Inventario2026!' -C -d InventarioDB -W \
  -Q "SET NOCOUNT ON; SELECT codigo, stock FROM dbo.producto_inventario ORDER BY id"; }
json() { python3 -m json.tool 2>/dev/null || cat; }

paso "0. Datos de prueba limpios (MySQL vacío y stock 10/20/30)"
$MYSQL_CMD pedidosdb < "$RAIZ/database/mysql/04_reset_datos_prueba.sql"
docker exec -i "$CONT" /opt/mssql-tools18/bin/sqlcmd -S localhost -U inventario_app -P 'Inventario2026!' -C -d InventarioDB -Q \
  "UPDATE dbo.producto_inventario SET stock=10 WHERE codigo='LAP-001'; UPDATE dbo.producto_inventario SET stock=20 WHERE codigo='MON-001'; UPDATE dbo.producto_inventario SET stock=30 WHERE codigo='TEC-001'" >/dev/null
sql_stock

paso "1. C1 · Registro por el Gateway (Pedidos reserva stock en Jakarta y guarda en MySQL)"
curl -s -X POST "$G/api/v1/pedidos" -H 'Content-Type: application/json' \
  -d '{"cliente":"Ana Torres","productoCodigo":"LAP-001","cantidad":2}' -w '\nHTTP %{http_code}\n'
$MYSQL_CMD -t pedidosdb -e "SELECT id, cliente, producto_codigo, cantidad, total, revisado FROM pedido"
sql_stock

paso "2. C2 · Revisión válida (UPDATE + INSERT en una transacción local)"
curl -s -X POST "$G/api/v1/pedidos/1/revisiones" -H 'Content-Type: application/json' -d '{"observacion":"Conforme"}' -w '\nHTTP %{http_code}\n'
$MYSQL_CMD -t pedidosdb -e "SELECT id, revisado FROM pedido; SELECT * FROM pedido_revision"

paso "3. Reportes lee la revisión desde Pedidos (cliente HTTP) y calcula el resumen"
curl -s "$G/api/v1/reportes/revisiones?estado=REVISADO" | json
curl -s "$G/api/v1/reportes/estadisticas/revisiones" | json

paso "4. C3 · Duplicado: 409 y la fila no cambia"
curl -s -X POST "$G/api/v1/pedidos/1/revisiones" -H 'Content-Type: application/json' -d '{"observacion":"Otra"}' -w '\nHTTP %{http_code}\n'
$MYSQL_CMD -t pedidosdb -e "SELECT pedido_id, observacion FROM pedido_revision"

paso "5. C7 · La reserva de Inventario no está publicada por el Gateway"
curl -s -o /dev/null -w 'POST reservas por Gateway -> HTTP %{http_code}\n' -X POST "$G/api/v1/inventario/productos/codigo/LAP-001/reservas" \
  -H 'Content-Type: application/json' -d '{"cantidad":1}'
curl -s "$G/api/v1/inventario/productos/codigo/LAP-001/stock" | json
echo; echo "Fin de la demostración. Muestra ahora la vista /supervision/pedidos y Eureka en el navegador."
