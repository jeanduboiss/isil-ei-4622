"""Genera la colección y el entorno de Postman de la EI.
Uso: python3 herramientas/generar_postman.py
Escribe postman/EI_Revision_Distribuida.postman_collection.json y
postman/EI_Local.postman_environment.json."""
import json, os, uuid

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "postman")

def req(nombre, metodo, ruta, tests, cuerpo=None, prerequest=None, descripcion=""):
    url = "{{baseGateway}}" + ruta
    partes = ruta.split("?")
    item = {
        "name": nombre,
        "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": tests}}],
        "request": {
            "method": metodo,
            "header": [{"key": "Content-Type", "value": "application/json"}] if cuerpo is not None else [],
            "url": {"raw": url, "host": ["{{baseGateway}}"], "path": [p for p in partes[0].split("/") if p]},
            "description": descripcion,
        },
    }
    if len(partes) > 1:
        item["request"]["url"]["query"] = [
            {"key": kv.split("=")[0], "value": kv.split("=")[1]} for kv in partes[1].split("&")]
    if cuerpo is not None:
        item["request"]["body"] = {"mode": "raw", "raw": cuerpo,
                                   "options": {"raw": {"language": "json"}}}
    if prerequest:
        item["event"].insert(0, {"listen": "prerequest", "script": {"type": "text/javascript", "exec": prerequest}})
    return item

items = [
    req("01 Registro de pedido (C1)", "POST", "/api/v1/pedidos", [
        "pm.test('201 Created', () => pm.response.to.have.status(201));",
        "const j = pm.response.json();",
        "pm.test('DTO con id y total = precio x cantidad', () => {",
        "  pm.expect(j.id).to.be.a('number');",
        "  pm.expect(j.cliente).to.eql(pm.environment.get('cliente'));",
        "  pm.expect(Number(j.total)).to.eql(Number(j.precioUnitario) * j.cantidad);",
        "});",
        "pm.test('Content-Type JSON', () => pm.expect(pm.response.headers.get('Content-Type')).to.include('application/json'));",
        "pm.environment.set('pedidoId', j.id);",
    ], cuerpo='{"cliente":"{{cliente}}","productoCodigo":"TEC-001","cantidad":1}',
        prerequest=["pm.environment.set('cliente', 'Postman ' + Date.now());"],
        descripcion="Crea un pedido pasando por el Gateway; Pedidos reserva stock en Jakarta (SQL Server)."),
    req("02 Registro de segundo pedido, queda pendiente", "POST", "/api/v1/pedidos", [
        "pm.test('201 Created', () => pm.response.to.have.status(201));",
        "const j = pm.response.json();",
        "pm.test('Nuevo ID distinto del primero', () => pm.expect(j.id).to.not.eql(Number(pm.environment.get('pedidoId'))));",
        "pm.environment.set('pedidoPendienteId', j.id);",
    ], cuerpo='{"cliente":"{{cliente}} pendiente","productoCodigo":"TEC-001","cantidad":2}'),
    req("03 Revisión válida (C2)", "POST", "/api/v1/pedidos/{{pedidoId}}/revisiones", [
        "pm.test('201 Created', () => pm.response.to.have.status(201));",
        "const j = pm.response.json();",
        "pm.test('DTO: pedidoId, revisado, observacion, fechaRevision', () => {",
        "  pm.expect(j.pedidoId).to.eql(Number(pm.environment.get('pedidoId')));",
        "  pm.expect(j.revisado).to.eql(true);",
        "  pm.expect(j.observacion).to.eql('Conforme');",
        "  pm.expect(j.fechaRevision).to.be.a('string');",
        "});",
    ], cuerpo='{"observacion":"Conforme"}'),
    req("04 Revisión duplicada, 409 (C3)", "POST", "/api/v1/pedidos/{{pedidoId}}/revisiones", [
        "pm.test('409 Conflict', () => pm.response.to.have.status(409));",
        "const j = pm.response.json();",
        "pm.test('Mensaje del contrato y sin traza técnica', () => {",
        "  pm.expect(j.detail).to.include('ya fue revisado');",
        "  pm.expect(JSON.stringify(j)).to.not.include('Exception');",
        "});",
    ], cuerpo='{"observacion":"Otra observación"}'),
    req("05 Observación vacía, 400 (C4)", "POST", "/api/v1/pedidos/{{pedidoPendienteId}}/revisiones", [
        "pm.test('400 Bad Request', () => pm.response.to.have.status(400));",
        "pm.test('Detalle menciona la observación', () => pm.expect(pm.response.json().detail).to.include('observación'));",
    ], cuerpo='{"observacion":"   "}'),
    req("06 ID inexistente, 404 (C4)", "POST", "/api/v1/pedidos/999999/revisiones", [
        "pm.test('404 Not Found', () => pm.response.to.have.status(404));",
        "pm.test('Detalle menciona el ID', () => pm.expect(pm.response.json().detail).to.include('999999'));",
    ], cuerpo='{"observacion":"Conforme"}'),
    req("07 Estado inválido, 400 (C4)", "GET", "/api/v1/reportes/revisiones?estado=ANULADO", [
        "pm.test('400 Bad Request', () => pm.response.to.have.status(400));",
        "pm.test('Mensaje del contrato', () => pm.expect(pm.response.json().detail).to.include('PENDIENTE o REVISADO'));",
    ]),
    req("08 Listado filtrado PENDIENTE y REVISADO (C5)", "GET", "/api/v1/reportes/revisiones?estado=PENDIENTE", [
        "pm.test('200 OK', () => pm.response.to.have.status(200));",
        "const lista = pm.response.json();",
        "pm.test('Todos pendientes, con observación y fecha nulas', () => {",
        "  pm.expect(lista).to.be.an('array').that.is.not.empty;",
        "  lista.forEach(f => { pm.expect(f.revisado).to.eql(false); pm.expect(f.observacion).to.eql(null); pm.expect(f.fechaRevision).to.eql(null); });",
        "});",
        "pm.test('Incluye el pedido pendiente creado', () => pm.expect(lista.map(f => f.pedidoId)).to.include(Number(pm.environment.get('pedidoPendienteId'))));",
        "pm.test('No incluye el pedido revisado', () => pm.expect(lista.map(f => f.pedidoId)).to.not.include(Number(pm.environment.get('pedidoId'))));",
        "pm.test('Campos del contrato', () => ['pedidoId','cliente','productoCodigo','total','revisado','observacion','fechaRevision'].forEach(k => pm.expect(lista[0]).to.have.property(k)));",
    ]),
    req("09 Listado REVISADO (C5)", "GET", "/api/v1/reportes/revisiones?estado=REVISADO", [
        "pm.test('200 OK', () => pm.response.to.have.status(200));",
        "const lista = pm.response.json();",
        "const fila = lista.find(f => f.pedidoId === Number(pm.environment.get('pedidoId')));",
        "pm.test('Todos revisados', () => lista.forEach(f => pm.expect(f.revisado).to.eql(true)));",
        "pm.test('El pedido revisado trae observación y fecha', () => {",
        "  pm.expect(fila).to.not.be.undefined;",
        "  pm.expect(fila.observacion).to.eql('Conforme');",
        "  pm.expect(fila.fechaRevision).to.be.a('string');",
        "});",
    ]),
    req("10 Resumen de revisiones (C5)", "GET", "/api/v1/reportes/estadisticas/revisiones", [
        "pm.test('200 OK', () => pm.response.to.have.status(200));",
        "const r = pm.response.json();",
        "pm.test('Totales coherentes', () => {",
        "  pm.expect(r.totalPedidos).to.eql(r.totalRevisados + r.totalPendientes);",
        "  pm.expect(r.totalRevisados).to.be.at.least(1);",
        "  pm.expect(r.totalPendientes).to.be.at.least(1);",
        "});",
        "pm.test('Porcentaje = revisados / total', () => pm.expect(r.porcentajeRevisado).to.be.closeTo(r.totalRevisados * 100 / r.totalPedidos, 0.01));",
    ]),
    req("11 Stock público por Gateway (C7)", "GET", "/api/v1/inventario/productos/codigo/TEC-001/stock", [
        "pm.test('200 OK', () => pm.response.to.have.status(200));",
        "pm.test('JSON con stock numérico', () => pm.expect(pm.response.json().stock).to.be.a('number'));",
    ]),
    req("12 La reserva de stock NO está publicada (C7)", "POST", "/api/v1/inventario/productos/codigo/TEC-001/reservas", [
        "pm.test('404: el Gateway no publica la reserva', () => pm.response.to.have.status(404));",
    ], cuerpo='{"cantidad":1}'),
    req("13 Health del Gateway (C7)", "GET", "/actuator/health", [
        "pm.test('200 y status UP', () => { pm.response.to.have.status(200); pm.expect(pm.response.json().status).to.eql('UP'); });",
    ]),
]

coleccion = {
    "info": {
        "_postman_id": str(uuid.uuid5(uuid.NAMESPACE_URL, "isil-ei-4622-revision")),
        "name": "EI 4622 - Revisión distribuida de pedidos",
        "description": "Pruebas de la EI por el Gateway (baseGateway). Cada ejecución crea sus propios pedidos; "
                       "para repetir con datos limpios se ejecutan los scripts de reinicio de database/.",
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "item": items,
}
entorno = {
    "id": str(uuid.uuid5(uuid.NAMESPACE_URL, "isil-ei-4622-entorno")),
    "name": "EI Local",
    "values": [
        {"key": "baseGateway", "value": "http://localhost:18080", "type": "default", "enabled": True},
        {"key": "cliente", "value": "", "type": "default", "enabled": True},
        {"key": "pedidoId", "value": "", "type": "default", "enabled": True},
        {"key": "pedidoPendienteId", "value": "", "type": "default", "enabled": True},
    ],
    "_postman_variable_scope": "environment",
}
os.makedirs(RAIZ, exist_ok=True)
with open(os.path.join(RAIZ, "EI_Revision_Distribuida.postman_collection.json"), "w", encoding="utf-8") as f:
    json.dump(coleccion, f, ensure_ascii=False, indent=2)
with open(os.path.join(RAIZ, "EI_Local.postman_environment.json"), "w", encoding="utf-8") as f:
    json.dump(entorno, f, ensure_ascii=False, indent=2)
print("Colección:", len(items), "solicitudes")
