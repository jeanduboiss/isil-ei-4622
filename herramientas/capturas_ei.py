"""Capturas de la EI con Chrome headless (Playwright). Solo laboratorio local.
Uso: python capturas_ei.py <carpeta-de-salida>
Requiere la solución en marcha y datos con al menos un pedido pendiente (ID 2)."""
import sys, os
from playwright.sync_api import sync_playwright

WEB = "http://localhost:8081/sistema-pedidos"
EUREKA = "http://localhost:8761"
CLAVES = {"operador": "OperadorDemo2026!", "consulta": "ConsultaDemo2026!"}
salida = sys.argv[1]
os.makedirs(salida, exist_ok=True)

def ruta(n):
    return os.path.join(salida, n + ".png")

def entrar(navegador, usuario, ancho=1280):
    pagina = navegador.new_page(viewport={"width": ancho, "height": 800}, device_scale_factor=1.5)
    pagina.goto(WEB + "/login")
    pagina.fill("#username", usuario)
    pagina.fill("#password", CLAVES[usuario])
    pagina.click("button[type=submit]")
    pagina.wait_for_load_state("networkidle")
    return pagina

def enviar_revision(pagina, pedido_id, observacion):
    """Envía el formulario de revisión con el token CSRF de la página (incluso con observación vacía)."""
    pagina.goto(WEB + "/supervision/pedidos")
    with pagina.expect_navigation() as nav:
        pagina.evaluate("""([id, obs]) => {
            const token = document.querySelector('input[name=_csrf]').value;
            const f = document.createElement('form');
            f.method = 'post';
            f.action = '/sistema-pedidos/supervision/pedidos/' + id + '/revisar';
            for (const [k, v] of [['_csrf', token], ['observacion', obs]]) {
                const i = document.createElement('input');
                i.type = 'hidden'; i.name = k; i.value = v; f.appendChild(i);
            }
            document.body.appendChild(f);
            f.submit();
        }""", [str(pedido_id), observacion])
    return nav.value.status

with sync_playwright() as p:
    navegador = p.chromium.launch(channel="chrome", headless=True)

    # Eureka
    e = navegador.new_page(viewport={"width": 1280, "height": 800}, device_scale_factor=1.5)
    e.goto(EUREKA)
    e.wait_for_load_state("networkidle")
    e.screenshot(path=ruta("eureka"), full_page=True)

    # Pedidos (registro) y supervisión como operador
    op = entrar(navegador, "operador")
    op.goto(WEB + "/pedidos")
    op.screenshot(path=ruta("web-pedidos"), full_page=True)
    op.goto(WEB + "/supervision/pedidos")
    op.screenshot(path=ruta("web-supervision-antes"), full_page=True)
    op.goto(WEB + "/supervision/pedidos?estado=PENDIENTE")
    op.screenshot(path=ruta("web-supervision-filtro"), full_page=True)

    # Revisión válida: PRG con mensaje de éxito
    estado = enviar_revision(op, 2, "Stock y precio verificados")
    print("revisión válida:", estado)
    op.screenshot(path=ruta("web-revision-ok"), full_page=True)

    # Duplicada: 409 con mensaje comprensible
    estado = enviar_revision(op, 2, "Segundo intento")
    print("duplicada:", estado)
    op.screenshot(path=ruta("web-revision-409"), full_page=True)

    # Observación vacía: 400
    estado = enviar_revision(op, 3, "   ")
    print("vacía:", estado)
    op.screenshot(path=ruta("web-revision-400"), full_page=True)

    # ID inexistente: 404
    estado = enviar_revision(op, 999999, "Conforme")
    print("inexistente:", estado)
    op.screenshot(path=ruta("web-revision-404"), full_page=True)

    # CSRF: sin token el POST se rechaza
    op.goto(WEB + "/supervision/pedidos")
    r = op.evaluate("""async () => {
        const resp = await fetch('/sistema-pedidos/supervision/pedidos/3/revisar', {
            method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'},
            body: 'observacion=Sin%20token'});
        return resp.status;
    }""")
    print("sin CSRF:", r)

    # Consulta: solo lectura
    co = entrar(navegador, "consulta")
    co.goto(WEB + "/supervision/pedidos")
    co.screenshot(path=ruta("web-supervision-consulta"), full_page=True)
    navegador.close()
