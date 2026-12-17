#!/usr/bin/env python3
"""Casos C1 a C7 de la EI sobre la solución en ejecución.

Registra resultado esperado, observado y PASS/FAIL, con la evidencia de cada paso
(solicitud, respuesta, filas de MySQL y stock de SQL Server). Las consultas directas
a MySQL y SQL Server son solo de verificación; el negocio se ejecuta por el Gateway.

Uso:
  python3 scripts/casos_c1_c7.py --reset          reinicia datos de prueba y ejecuta los casos
  python3 scripts/casos_c1_c7.py                  ejecuta sin reiniciar

Variables de entorno (todas con valores de laboratorio por defecto):
  BASE_GATEWAY   http://localhost:18080
  BASE_WEB       http://localhost:8081/sistema-pedidos
  MYSQL_CMD      "mysql -u root"       (cuenta con permiso para reiniciar y crear el disparador)
  MSSQL_CONT     ei-sqlserver          (nombre del contenedor de SQL Server)
  OPERADOR_PWD   contraseña del usuario operador de Web (la de application.properties)
"""
import json, os, re, subprocess, sys, time, urllib.error, urllib.request, http.cookiejar, html
import xml.etree.ElementTree as ET

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
GATEWAY = os.environ.get("BASE_GATEWAY", "http://localhost:18080")
WEB = os.environ.get("BASE_WEB", "http://localhost:8081/sistema-pedidos")
MYSQL = os.environ.get("MYSQL_CMD", "mysql -u root").split()
CONT = os.environ.get("MSSQL_CONT", "ei-sqlserver")
OPERADOR_PWD = os.environ.get("OPERADOR_PWD", "OperadorDemo2026!")
SALIDA = os.path.join(RAIZ, "evidencia")
os.makedirs(SALIDA, exist_ok=True)

lineas = []      # texto de evidencia
resultados = []  # una fila por caso

def log(t=""):
    print(t)
    lineas.append(t)

def http_json(metodo, url, cuerpo=None):
    datos = json.dumps(cuerpo).encode() if cuerpo is not None else None
    r = urllib.request.Request(url, data=datos, method=metodo,
                               headers={"Content-Type": "application/json", "Accept": "application/json"})
    try:
        with urllib.request.urlopen(r, timeout=15) as resp:
            texto = resp.read().decode()
            estado = resp.status
    except urllib.error.HTTPError as e:
        texto, estado = e.read().decode(), e.code
    try:
        cuerpo_resp = json.loads(texto) if texto else None
    except json.JSONDecodeError:
        cuerpo_resp = texto
    ruta = url.replace(GATEWAY, "{{baseGateway}}")
    log(f"  $ {metodo} {ruta}" + (f"  body={json.dumps(cuerpo, ensure_ascii=False)}" if cuerpo is not None else ""))
    log(f"    -> HTTP {estado}  {json.dumps(cuerpo_resp, ensure_ascii=False) if cuerpo_resp is not None else ''}")
    return estado, cuerpo_resp

def mysql(sql, admin_db=True):
    r = subprocess.run(MYSQL + ["-N", "-B", "pedidosdb", "-e", sql], capture_output=True, text=True)
    if r.returncode != 0:
        raise RuntimeError(r.stderr)
    return [f.split("\t") for f in r.stdout.strip().splitlines() if f]

def mysql_tabla(sql):
    r = subprocess.run(MYSQL + ["-t", "pedidosdb", "-e", sql], capture_output=True, text=True)
    log("  MySQL> " + sql.strip().replace("\n", " "))
    for l in r.stdout.rstrip().splitlines():
        log("    " + l)
    return r.stdout

def mssql(sql, usuario="inventario_app", clave="Inventario2026!"):
    r = subprocess.run(["docker", "exec", CONT, "/opt/mssql-tools18/bin/sqlcmd", "-S", "localhost",
                        "-U", usuario, "-P", clave, "-C", "-d", "InventarioDB", "-h", "-1", "-W",
                        "-s", "|", "-Q", "SET NOCOUNT ON; " + sql], capture_output=True, text=True)
    return [l.split("|") for l in r.stdout.strip().splitlines() if l.strip()]

def stock(codigo):
    return int(mssql(f"SELECT stock FROM dbo.producto_inventario WHERE codigo='{codigo}'")[0][0])

def stock_tabla():
    r = subprocess.run(["docker", "exec", CONT, "/opt/mssql-tools18/bin/sqlcmd", "-S", "localhost",
                        "-U", "inventario_app", "-P", "Inventario2026!", "-C", "-d", "InventarioDB", "-W",
                        "-Q", "SET NOCOUNT ON; SELECT codigo, nombre, precio, stock FROM dbo.producto_inventario ORDER BY id"],
                       capture_output=True, text=True)
    log("  SQL Server> SELECT codigo, nombre, precio, stock FROM dbo.producto_inventario")
    for l in r.stdout.rstrip().splitlines():
        log("    " + l)

def sesion_web():
    jar = http.cookiejar.CookieJar()
    op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar),
                                     urllib.request.HTTPRedirectHandler())
    pagina = op.open(WEB + "/login").read().decode()
    token = re.search(r'name="_csrf"[^>]*value="([^"]+)"', pagina).group(1)
    datos = urllib.parse.urlencode({"username": "operador", "password": OPERADOR_PWD, "_csrf": token}).encode()
    op.open(urllib.request.Request(WEB + "/login", data=datos))
    return op

def caso(codigo, titulo, esperado, observado, ok):
    resultados.append({"caso": codigo, "titulo": titulo, "esperado": esperado,
                       "observado": observado, "resultado": "PASS" if ok else "FAIL"})
    log(f"  => {codigo} {'PASS' if ok else 'FAIL'}: {observado}")
    log()

def reiniciar():
    log("== Reinicio de datos de prueba")
    subprocess.run(MYSQL + ["pedidosdb"], stdin=open(os.path.join(RAIZ, "database/mysql/04_reset_datos_prueba.sql")), check=True)
    mssql("UPDATE dbo.producto_inventario SET stock=10 WHERE codigo='LAP-001'; "
          "UPDATE dbo.producto_inventario SET stock=20 WHERE codigo='MON-001'; "
          "UPDATE dbo.producto_inventario SET stock=30 WHERE codigo='TEC-001';")
    log("  pedido y pedido_revision vacías; stock LAP-001=10, MON-001=20, TEC-001=30")
    log()

def esperar_solucion(segundos=150):
    """Espera a que el Gateway resuelva Pedidos y Reportes por Eureka (tras arrancar o reiniciar)."""
    limite = time.time() + segundos
    while time.time() < limite:
        try:
            a = urllib.request.urlopen(GATEWAY + "/api/v1/pedidos", timeout=5).status
            b = urllib.request.urlopen(GATEWAY + "/api/v1/reportes/estadisticas/revisiones", timeout=5).status
            if a == 200 and b == 200:
                return
        except Exception:
            pass
        time.sleep(3)
    raise SystemExit("La solución no respondió por el Gateway; revisa los servicios y Eureka.")

esperar_solucion()
if "--reset" in sys.argv:
    reiniciar()

log(f"Casos C1-C7 · baseGateway={GATEWAY} · {time.strftime('%Y-%m-%d %H:%M:%S')}")
log()

# ---------------------------------------------------------------- C1
log("== C1 · Registro integrado")
stock_tabla()
antes = stock("LAP-001")
est, p1 = http_json("POST", GATEWAY + "/api/v1/pedidos",
                    {"cliente": "Ana Torres", "productoCodigo": "LAP-001", "cantidad": 2})
id1 = p1["id"] if isinstance(p1, dict) else None
fila = mysql(f"SELECT id, total, revisado FROM pedido WHERE id={id1}") if id1 else []
mysql_tabla(f"SELECT id, cliente, producto_codigo, cantidad, total, revisado FROM pedido WHERE id={id1}")
despues = stock("LAP-001")
stock_tabla()
ok = (est == 201 and fila and float(fila[0][1]) == float(p1["total"]) == 5000.0 and fila[0][2] == "0"
      and antes - despues == 2)
caso("C1", "Registro integrado",
     "201; el ID y el total (5000.00) coinciden en MySQL; el stock de LAP-001 baja 2 en SQL Server",
     f"HTTP {est}; MySQL id={fila[0][0] if fila else '-'} total={fila[0][1] if fila else '-'}; stock {antes} -> {despues}", ok)

# ---------------------------------------------------------------- C2
log("== C2 · Revisión válida")
est2, r2 = http_json("POST", f"{GATEWAY}/api/v1/pedidos/{id1}/revisiones", {"observacion": "Conforme"})
mysql_tabla(f"SELECT id, revisado FROM pedido WHERE id={id1}")
mysql_tabla(f"SELECT id, pedido_id, observacion, fecha_revision FROM pedido_revision WHERE pedido_id={id1}")
revisado = mysql(f"SELECT revisado FROM pedido WHERE id={id1}")[0][0]
filas = int(mysql(f"SELECT COUNT(*) FROM pedido_revision WHERE pedido_id={id1}")[0][0])
estl, lista = http_json("GET", f"{GATEWAY}/api/v1/reportes/revisiones?estado=REVISADO")
ests, resumen = http_json("GET", f"{GATEWAY}/api/v1/reportes/estadisticas/revisiones")
web = sesion_web()
pagina = web.open(WEB + "/supervision/pedidos").read().decode()
pagina_txt = html.unescape(re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", pagina)))
en_jsp = bool(re.search(rf"\b{id1}\b Ana Torres LAP-001 S/ 5,?000\.00 REVISADO Conforme", pagina_txt))
log(f"  JSP GET /supervision/pedidos (operador): fila del pedido {id1} con REVISADO y observación -> {en_jsp}")
ok = (est2 == 201 and r2["pedidoId"] == id1 and r2["revisado"] is True and revisado == "1" and filas == 1
      and any(f["pedidoId"] == id1 for f in lista) and resumen["totalRevisados"] == 1 and en_jsp)
caso("C2", "Revisión válida",
     "201 con el DTO; revisado=1 y una sola fila en pedido_revision; el JSP y Reportes muestran el mismo ID",
     f"HTTP {est2}; revisado={revisado}; filas={filas}; Reportes lista el ID {id1}; JSP lo muestra: {en_jsp}", ok)

# ---------------------------------------------------------------- C3
log("== C3 · Revisión duplicada")
est3, r3 = http_json("POST", f"{GATEWAY}/api/v1/pedidos/{id1}/revisiones", {"observacion": "Otra observación"})
mysql_tabla(f"SELECT pedido_id, observacion FROM pedido_revision WHERE pedido_id={id1}")
obs = mysql(f"SELECT observacion FROM pedido_revision WHERE pedido_id={id1}")[0][0]
filas3 = int(mysql(f"SELECT COUNT(*) FROM pedido_revision WHERE pedido_id={id1}")[0][0])
caso("C3", "Revisión duplicada", "409; la observación y la cantidad de filas no cambian",
     f"HTTP {est3}; observación='{obs}'; filas={filas3}", est3 == 409 and obs == "Conforme" and filas3 == 1)

# ---------------------------------------------------------------- C4
log("== C4 · Validaciones")
est, p2 = http_json("POST", GATEWAY + "/api/v1/pedidos", {"cliente": "Luis Ramos", "productoCodigo": "MON-001", "cantidad": 1})
id2 = p2["id"]
filas_antes = int(mysql("SELECT COUNT(*) FROM pedido_revision")[0][0])
e_vacia, _ = http_json("POST", f"{GATEWAY}/api/v1/pedidos/{id2}/revisiones", {"observacion": "   "})
e_inex, _ = http_json("POST", f"{GATEWAY}/api/v1/pedidos/999999/revisiones", {"observacion": "Conforme"})
e_est, _ = http_json("GET", f"{GATEWAY}/api/v1/reportes/revisiones?estado=ANULADO")
filas_desp = int(mysql("SELECT COUNT(*) FROM pedido_revision")[0][0])
rev2 = mysql(f"SELECT revisado FROM pedido WHERE id={id2}")[0][0]
mysql_tabla("SELECT id, revisado FROM pedido")
caso("C4", "Validaciones",
     "observación vacía 400; ID inexistente 404; estado inválido 400; sin cambios parciales",
     f"{e_vacia} / {e_inex} / {e_est}; filas {filas_antes} -> {filas_desp}; pedido {id2} revisado={rev2}",
     (e_vacia, e_inex, e_est) == (400, 404, 400) and filas_antes == filas_desp and rev2 == "0")

# ---------------------------------------------------------------- C5
log("== C5 · Contrato de consulta")
ep, pend = http_json("GET", f"{GATEWAY}/api/v1/reportes/revisiones?estado=PENDIENTE")
er, revi = http_json("GET", f"{GATEWAY}/api/v1/reportes/revisiones?estado=REVISADO")
et, todos = http_json("GET", f"{GATEWAY}/api/v1/reportes/revisiones")
es, res = http_json("GET", f"{GATEWAY}/api/v1/reportes/estadisticas/revisiones")
ok = (ep == er == et == es == 200 and [f["pedidoId"] for f in pend] == [id2] and [f["pedidoId"] for f in revi] == [id1]
      and len(todos) == 2 and res == {"totalPedidos": 2, "totalRevisados": 1, "totalPendientes": 1, "porcentajeRevisado": 50.0}
      and pend[0]["observacion"] is None and revi[0]["observacion"] == "Conforme")
caso("C5", "Contrato de consulta",
     "200; PENDIENTE=[ID 2]; REVISADO=[ID 1]; sin filtro=2 filas; resumen 2/1/1 y 50.0 %",
     f"pendientes={[f['pedidoId'] for f in pend]}, revisados={[f['pedidoId'] for f in revi]}, todos={len(todos)}, resumen={res}", ok)

# ---------------------------------------------------------------- C6
log("== C6 · Rollback local")
log("  (a) Prueba de integración (H2) que fuerza el fallo del INSERT tras el UPDATE")
prueba = subprocess.run(["mvn", "-q", "test", "-Dtest=PedidoRevisionIntegrationTest"],
                        cwd=os.path.join(RAIZ, "pedidos-service"), capture_output=True, text=True)
xml = os.path.join(RAIZ, "pedidos-service/target/surefire-reports/TEST-com.isil.pe.revision.PedidoRevisionIntegrationTest.xml")
casos_xml = [(c.get("name"), c.find("failure") is None and c.find("error") is None) for c in ET.parse(xml).getroot().iter("testcase")]
for nombre, bien in casos_xml:
    log(f"    {'OK ' if bien else 'FALLA'} {nombre}")
rollback_h2 = all(b for n, b in casos_xml if "revierte" in n.lower()) and any("revierte" in n.lower() for n, _ in casos_xml)
log("  (b) Rollback real en MySQL: disparador temporal que rechaza el INSERT en pedido_revision")
est, p3 = http_json("POST", GATEWAY + "/api/v1/pedidos", {"cliente": "Rosa Vega", "productoCodigo": "TEC-001", "cantidad": 1})
id3 = p3["id"]
filas6a = int(mysql("SELECT COUNT(*) FROM pedido_revision")[0][0])
subprocess.run(MYSQL + ["pedidosdb", "-e",
    "CREATE TRIGGER trg_fallo_revision BEFORE INSERT ON pedido_revision FOR EACH ROW "
    "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo forzado de la prueba C6'"], check=True)
try:
    e6, r6 = http_json("POST", f"{GATEWAY}/api/v1/pedidos/{id3}/revisiones", {"observacion": "Debe revertirse"})
    mysql_tabla(f"SELECT id, revisado FROM pedido WHERE id={id3}")
finally:
    subprocess.run(MYSQL + ["pedidosdb", "-e", "DROP TRIGGER IF EXISTS trg_fallo_revision"], check=True)
rev3 = mysql(f"SELECT revisado FROM pedido WHERE id={id3}")[0][0]
filas6b = int(mysql("SELECT COUNT(*) FROM pedido_revision")[0][0])
log("  Disparador retirado.")
caso("C6", "Rollback local",
     "el INSERT falla después del UPDATE: pedido.revisado vuelve a 0 y no queda fila nueva",
     f"H2: {'pruebas de rollback OK' if rollback_h2 else 'FALLA'}; MySQL: HTTP {e6}, revisado={rev3}, filas {filas6a} -> {filas6b}",
     rollback_h2 and e6 == 500 and rev3 == "0" and filas6a == filas6b)

# ---------------------------------------------------------------- C7
log("== C7 · Descubrimiento y balanceo")
req = urllib.request.Request("http://localhost:8761/eureka/apps", headers={"Accept": "application/json"})
apps = json.loads(urllib.request.urlopen(req, timeout=10).read())["applications"]["application"]
eureka = {a["name"]: [i["status"] for i in a["instance"]] for a in apps}
for n, s in sorted(eureka.items()):
    log(f"  Eureka: {n} -> {s}")
salud = {}
for nombre, url in [("discovery-server", "http://localhost:8761/actuator/health"),
                    ("pedidos-service", "http://localhost:8085/actuator/health"),
                    ("pedidos-reportes-service", "http://localhost:8083/pedidos-reportes-service/actuator/health"),
                    ("api-gateway", GATEWAY + "/actuator/health")]:
    e, c = http_json("GET", url)
    salud[nombre] = (e, c.get("status") if isinstance(c, dict) else None)
resp = web.open(WEB + "/actuator/health").read().decode()
salud["pedidos-web-client"] = (200, json.loads(resp).get("status"))
log(f"  $ GET {WEB}/actuator/health (operador) -> {resp}")
e_stock, s = http_json("GET", GATEWAY + "/api/v1/inventario/productos/codigo/LAP-001/stock")
e_cat, _ = http_json("GET", GATEWAY + "/api/v1/inventario/productos")
e_res, _ = http_json("POST", GATEWAY + "/api/v1/inventario/productos/codigo/LAP-001/reservas", {"cantidad": 1})
e_rev, _ = http_json("GET", GATEWAY + "/api/v1/pedidos/revisiones")
log(f"  stock LAP-001 sin cambios por la consulta pública: {stock('LAP-001')}")
ok = (all(eureka.get(n) == ["UP"] for n in ("API-GATEWAY", "PEDIDOS-SERVICE", "PEDIDOS-REPORTES-SERVICE"))
      and all(v == (200, "UP") for v in salud.values()) and e_stock == 200 and e_cat == 200 and e_res == 404 and e_rev in (404, 405))
caso("C7", "Descubrimiento y balanceo",
     "Gateway, Pedidos y Reportes UP en Eureka; health UP en las cinco apps Spring; stock público 200; POST de reserva y lectura interna sin ruta pública (404)",
     f"Eureka={eureka}; health={ {k: v[1] for k, v in salud.items()} }; stock={e_stock}; catálogo={e_cat}; reserva={e_res}; revisiones internas={e_rev}", ok)

# ---------------------------------------------------------------- A1
log("== A1 · Consistencia MySQL - SQL Server (reserva confirmada y luego falla MySQL)")
stock_a = stock("TEC-001")
filas_a = int(mysql("SELECT COUNT(*) FROM pedido")[0][0])
subprocess.run(MYSQL + ["pedidosdb", "-e",
    "CREATE TRIGGER trg_fallo_pedido BEFORE INSERT ON pedido FOR EACH ROW "
    "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo forzado de la prueba A1'"], check=True)
try:
    ea, _ = http_json("POST", GATEWAY + "/api/v1/pedidos", {"cliente": "Prueba A1", "productoCodigo": "TEC-001", "cantidad": 1})
finally:
    subprocess.run(MYSQL + ["pedidosdb", "-e", "DROP TRIGGER IF EXISTS trg_fallo_pedido"], check=True)
stock_b = stock("TEC-001")
filas_b = int(mysql("SELECT COUNT(*) FROM pedido")[0][0])
log(f"  MySQL: pedidos {filas_a} -> {filas_b} (el INSERT falló y se revirtió)")
log(f"  SQL Server: stock de TEC-001 {stock_a} -> {stock_b} (la reserva HTTP ya estaba confirmada)")
inconsistente = ea >= 500 and filas_a == filas_b and stock_b == stock_a - 1
# Compensación manual de laboratorio: se devuelve la unidad reservada
mssql("UPDATE dbo.producto_inventario SET stock = stock + 1 WHERE codigo='TEC-001'")
log(f"  Compensación manual de laboratorio: stock de TEC-001 repuesto a {stock('TEC-001')}")
caso("A1", "Consistencia entre MySQL y SQL Server",
     "se documenta el límite: @Transactional no revierte la reserva HTTP; queda un descuadre que exige conciliación",
     f"HTTP {ea}; pedidos {filas_a} -> {filas_b}; stock {stock_a} -> {stock_b} (descuadre reproducido y repuesto a mano)", inconsistente)

# ---------------------------------------------------------------- resumen
log("== Matriz de resultados")
log(f"  {'Caso':<5}{'Resultado':<10}Observado")
for r in resultados:
    log(f"  {r['caso']:<5}{r['resultado']:<10}{r['observado']}")
with open(os.path.join(SALIDA, "casos_c1_c7.txt"), "w", encoding="utf-8") as f:
    f.write("\n".join(lineas) + "\n")
with open(os.path.join(SALIDA, "casos_c1_c7.json"), "w", encoding="utf-8") as f:
    json.dump(resultados, f, ensure_ascii=False, indent=2)
sys.exit(0 if all(r["resultado"] == "PASS" for r in resultados) else 1)
