# EI · Revisión distribuida de pedidos

Evaluación Integral de Desarrollo de Aplicaciones Empresariales Avanzado (NRC 4622, ciclo 2026-20, docente Carlos Nole).
Seis proyectos integrados: Spring Boot, Spring Cloud (Eureka y Gateway) y Jakarta EE en WildFly.

- Rama evaluada: `feature/ei-grupo-06`
- Commit inicial (ZIP del docente sin cambios): `bbf5df403bc24448c58e0db25f5039409a05d3f8`
- Autor: Jean Franco Dubois Benites (73212529@mail.isil.pe), trabajo individual, 100 % de participación.

## Qué contiene

| Carpeta | Rol | Puerto |
|---|---|---|
| `discovery-server` | Eureka Server | 8761 |
| `api-gateway` | Spring Cloud Gateway MVC | 18080 |
| `inventario-service` | Jakarta EE 11 en WildFly 41, SQL Server (InventarioDB) | 8082 `/inventario-service` |
| `pedidos-service` | Spring Boot REST, MySQL (pedidosdb) | 8085 |
| `pedidos-reportes-service` | Spring Boot REST, consultas y estadísticas | 8083 `/pedidos-reportes-service` |
| `pedidos-web-client` | Spring MVC + JSP, Spring Security | 8081 `/sistema-pedidos` |
| `database/mysql` | Scripts MySQL de la EI | |
| `postman` | Colección y entorno de Postman | |
| `scripts` | Arranque, parada y casos C1–C7 | |
| `origen-zip` | ZIP originales del docente | |

## Requisitos y versiones

- Java 21 (Temurin/OpenJDK) y Maven 3.9 o superior.
- Spring Boot 4.1.1 y Spring Cloud 2025.1.5 (según los POM de los ZIP). WildFly 41 se descarga con el plugin de Maven.
- MySQL 8 o superior (probado con MySQL 26.10).
- SQL Server 2022 Express. En Mac con chip ARM se usa el contenedor oficial con emulación x86 (OrbStack o Docker Desktop).
- Node 20 o superior solo para ejecutar la colección con Newman (opcional; también se importa en Postman).

## Preparar las bases de datos

MySQL:

```sh
mysql -u root < database/mysql/01_crear_bd_y_usuarios.sql
mysql -u root pedidosdb < database/mysql/02_esquema_pedido.sql
mysql -u root pedidosdb < database/mysql/03_migracion_revision.sql   # EI: revisado + pedido_revision
```

SQL Server (Mac ARM o cualquier equipo con Docker). La contraseña de `sa` es tuya; no se guarda en el repositorio:

```sh
docker run -d --name ei-sqlserver --platform linux/amd64 \
  -e ACCEPT_EULA=Y -e MSSQL_PID=Express -e MSSQL_SA_PASSWORD='<tu-clave-sa>' \
  -p 1433:1433 mcr.microsoft.com/mssql/server:2022-latest
for f in 01_crear_inventario 03_agregar_precio_catalogo 02_reset_stock_demo; do
  docker exec -i ei-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P '<tu-clave-sa>' -C -b \
    < inventario-service/database/$f.sql
done
```

En Windows con SQL Server instalado se ejecutan los mismos tres scripts en SSMS.

## Orden de arranque

1. Bases de datos (MySQL y SQL Server).
2. Inventario en WildFly (8082): `cd inventario-service && mvn clean wildfly:run` (deja la terminal ocupada).
3. Resto de proyectos Spring en el orden Eureka, Pedidos, Reportes, Gateway, Web:

```sh
bash scripts/arrancar-spring.sh      # compila y arranca los cinco; logs en logs/
bash scripts/detener-spring.sh       # los detiene por puerto
```

Después de arrancar o reiniciar un servicio, Eureka y el Gateway tardan hasta 60 segundos en reflejar el cambio.

## Variables de entorno y configuración

Todas tienen valor de laboratorio por defecto en `application.properties`; no hay secretos nuevos en el repositorio.

| Variable | Usada por | Valor por defecto |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | pedidos-service, reportes | `jdbc:mysql://localhost:3306/pedidosdb` y usuarios de `01_crear_bd_y_usuarios.sql` |
| `EUREKA_URL` | Gateway, Pedidos, Reportes | `http://localhost:8761/eureka/` |
| `INVENTARIO_URL` | Pedidos | `http://localhost:8082/inventario-service/api/inventario` (HTTP directo) |
| `INVENTARIO_ORIGIN` | Gateway | `http://localhost:8082` |
| `PEDIDOS_URL`, `PEDIDOS_LB` | Reportes | `http://pedidos-service` y `true` (Eureka + LoadBalancer). Con `PEDIDOS_LB=false` y `PEDIDOS_URL=http://localhost:8085` usa una URL fija |
| `GATEWAY_URL` | Web | `http://localhost:18080` |
| `PEDIDOS_OPERADOR_PASSWORD`, `PEDIDOS_CONSULTA_PASSWORD` | Web | contraseñas de laboratorio de `application.properties` |

Los tiempos de espera de los clientes HTTP están en `*.api.connect-timeout-ms` y `*.api.read-timeout-ms`.

## Rutas del Gateway (18080)

| Ruta pública | Método | Destino |
|---|---|---|
| `/api/v1/pedidos` | GET, POST | `lb://pedidos-service` |
| `/api/v1/pedidos/{id}/revisiones` | POST | `lb://pedidos-service` (nueva en la EI) |
| `/api/v1/reportes/**` | GET | `lb://pedidos-reportes-service`, reescrita a `/pedidos-reportes-service/api/v1/pedidos/**` |
| `/api/v1/inventario/productos` y `/productos/codigo/{codigo}/stock` | GET | WildFly `8082`, solo lectura |

La reserva de stock (`POST .../reservas`) y la lectura interna `GET /api/v1/pedidos/revisiones` no se publican.

## Contratos nuevos

`POST /api/v1/pedidos/{id}/revisiones` con `{"observacion":"Conforme"}`:

```json
{"pedidoId":1,"revisado":true,"observacion":"Conforme","fechaRevision":"2026-12-17T13:57:22"}
```

201 creado, 400 datos inválidos, 404 pedido inexistente, 409 ya revisado.

`GET /api/v1/reportes/revisiones?estado=PENDIENTE|REVISADO` (sin `estado` devuelve todos):

```json
[{"pedidoId":2,"cliente":"Luis Ramos","productoCodigo":"MON-001","total":850.00,
  "revisado":false,"observacion":null,"fechaRevision":null}]
```

200, 400 estado inválido, 503 si Pedidos no responde.

`GET /api/v1/reportes/estadisticas/revisiones`:

```json
{"totalPedidos":2,"totalRevisados":1,"totalPendientes":1,"porcentajeRevisado":50.0}
```

Vista web (usuarios `operador` y `consulta`): `GET /supervision/pedidos` y `POST /supervision/pedidos/{id}/revisar` (solo `operador`, con CSRF).

## Pruebas

```sh
# Java (cada proyecto Spring modificado)
(cd pedidos-service && mvn test)
(cd pedidos-reportes-service && mvn test)
(cd pedidos-web-client && mvn test)
(cd api-gateway && mvn test)

# Postman con Newman (13 solicitudes, 30 aserciones). Requiere la solución en marcha
npx newman@6 run postman/EI_Revision_Distribuida.postman_collection.json \
  -e postman/EI_Local.postman_environment.json

# Casos C1 a C7 y análisis de consistencia (reinicia los datos de prueba con --reset)
python3 scripts/casos_c1_c7.py --reset
```

La colección y el entorno también se importan en Postman (Runner). Cada corrida crea sus pedidos con un cliente único; para repetir con datos limpios:
`mysql -u root pedidosdb < database/mysql/04_reset_datos_prueba.sql` y `inventario-service/database/02_reset_stock_demo.sql`.

## Origen del código y cambios

- Base: los seis ZIP del docente (commit inicial, sin cambios).
- Núcleo de la PA4 reutilizado: repositorio JDBC, servicio transaccional, controlador y JSP de supervisión de `sistema-pedidos-springboot` (fork `jeanduboiss/isil-2026-ii`, rama `feature/pa4-dubois`, commit `9701771`). En la EI se migró la revisión a `pedidos-service` y la vista consume el Gateway.
- Cambios nuevos por proyecto: ver `git log --stat bbf5df4..HEAD` y el informe.

## Aporte individual

Trabajo individual de Jean Franco Dubois Benites (Grupo 6 en ISIL+, sin otros integrantes declarados). Todos los commits de `feature/ei-grupo-06` son suyos; la matriz de tareas, archivos y pruebas está en el informe.

## Demostración para el video

`bash scripts/demo_video.sh` recorre C1, C2, C3 y la ruta de reserva no publicada, con una pausa por paso.

## Limitaciones conocidas

- Una reserva confirmada en Inventario no se revierte si luego falla MySQL (`@Transactional` no cubre HTTP). No se repite el POST de reserva ni de revisión tras un timeout. El análisis está en el informe (caso A1).
- Las consultas históricas de Reportes siguen leyendo MySQL por JDBC (deuda documentada por el enunciado).
- Un solo nodo de cada servicio: el balanceo se demuestra con Eureka y LoadBalancer, no con réplicas.
- Inventario y Web no se registran en Eureka (el enunciado lo permite).
- Las contraseñas del repositorio son las de laboratorio de los ZIP; no usar fuera de un entorno local.
