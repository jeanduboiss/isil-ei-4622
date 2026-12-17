#!/usr/bin/env python3
"""Resume los resultados de mvn test leyendo target/surefire-reports de cada proyecto.
Uso: python3 scripts/resumen_surefire.py [proyecto ...]"""
import glob, os, sys
import xml.etree.ElementTree as ET

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
proyectos = sys.argv[1:] or ["pedidos-service", "pedidos-reportes-service", "pedidos-web-client", "api-gateway"]
total = fallos = 0
for p in proyectos:
    print(f"== {p}")
    for xml in sorted(glob.glob(os.path.join(RAIZ, p, "target/surefire-reports/TEST-*.xml"))):
        raiz = ET.parse(xml).getroot()
        clase = raiz.get("name").split(".")[-1]
        for caso in raiz.iter("testcase"):
            malo = caso.find("failure") is not None or caso.find("error") is not None
            omitido = caso.find("skipped") is not None
            total += 1
            fallos += 1 if malo else 0
            marca = "FALLA" if malo else ("omitida" if omitido else "OK")
            print(f"  {marca:<7} {clase}.{caso.get('name')}")
print(f"\nTotal: {total} pruebas, {fallos} fallas")
sys.exit(1 if fallos else 0)
