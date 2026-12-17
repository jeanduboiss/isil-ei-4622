<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Supervisión de Pedidos - ISIL</title>
    <c:url var="cssUrl" value="/assets/css/app.css"/>
    <link rel="stylesheet" href="${cssUrl}">
</head>
<body>
<div class="contenedor">
    <header class="cabecera">
        <div>
            <p class="eyebrow">EI · Spring MVC + Gateway + Eureka</p>
            <h1>Supervisión de pedidos</h1>
            <p class="subtitulo">
                Listado y resumen: Gateway → pedidos-reportes-service → pedidos-service.
                Revisión: Gateway → pedidos-service (una transacción local en MySQL).
            </p>
        </div>

        <div class="acciones-cabecera">
            <c:url var="pedidosUrl" value="/pedidos"/>
            <a href="${pedidosUrl}" class="boton-link boton-link-secundario">
                <span aria-hidden="true">←</span>
                Volver a pedidos
            </a>

            <c:url var="logoutUrl" value="/logout"/>
            <form method="post" action="${logoutUrl}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                <button type="submit">Cerrar sesión</button>
            </form>
        </div>
    </header>

    <c:if test="${not empty exito}">
        <div class="alerta exito"><c:out value="${exito}"/></div>
    </c:if>
    <c:if test="${not empty error}">
        <div class="alerta error"><c:out value="${error}"/></div>
    </c:if>
    <c:if test="${not servicioDisponible}">
        <div class="alerta error">
            <strong>Servicio no disponible.</strong>
            <c:out value="${avisoServicio}"/>
            Vuelve a intentarlo en unos minutos.
        </div>
    </c:if>

    <section class="tarjeta">
        <h2>Resumen de revisiones</h2>
        <div class="tabla-scroll">
            <table>
                <thead>
                <tr>
                    <th>Total pedidos</th>
                    <th>Revisados</th>
                    <th>Pendientes</th>
                    <th>% revisado</th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${not empty estadisticas}">
                        <tr>
                            <td><c:out value="${estadisticas.totalPedidos}"/></td>
                            <td><c:out value="${estadisticas.totalRevisados}"/></td>
                            <td><c:out value="${estadisticas.totalPendientes}"/></td>
                            <td>
                                <fmt:formatNumber value="${estadisticas.porcentajeRevisado}"
                                                  minFractionDigits="2" maxFractionDigits="2"/> %
                            </td>
                        </tr>
                    </c:when>
                    <c:otherwise>
                        <tr><td colspan="4" class="sin-datos">Resumen no disponible.</td></tr>
                    </c:otherwise>
                </c:choose>
                </tbody>
            </table>
        </div>
    </section>

    <section class="tarjeta">
        <div class="titulo-tabla-acciones">
            <h2>Pedidos y estado de revisión</h2>
            <c:url var="supervisionUrl" value="/supervision/pedidos"/>
            <form method="get" action="${supervisionUrl}" class="filtro-estado">
                <label>
                    Estado
                    <select name="estado">
                        <option value="" ${empty estado ? 'selected' : ''}>Todos</option>
                        <option value="PENDIENTE" ${estado == 'PENDIENTE' ? 'selected' : ''}>Pendiente</option>
                        <option value="REVISADO" ${estado == 'REVISADO' ? 'selected' : ''}>Revisado</option>
                    </select>
                </label>
                <button type="submit">Filtrar</button>
            </form>
        </div>

        <div class="tabla-scroll">
            <table>
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Cliente</th>
                    <th>Producto</th>
                    <th>Total</th>
                    <th>Estado</th>
                    <th>Observación / fecha de revisión</th>
                    <th>Acción</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="pedido" items="${pedidos}">
                    <tr class="${param.revisado == pedido.pedidoId ? 'fila-resaltada' : ''}">
                        <td><c:out value="${pedido.pedidoId}"/></td>
                        <td><c:out value="${pedido.cliente}"/></td>
                        <td><c:out value="${pedido.productoCodigo}"/></td>
                        <td>
                            S/ <fmt:formatNumber value="${pedido.total}"
                                                 minFractionDigits="2" maxFractionDigits="2"/>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${pedido.revisado}">
                                    <span class="etiqueta etiqueta-revisado">REVISADO</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="etiqueta etiqueta-pendiente">PENDIENTE</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:if test="${pedido.revisado}">
                                <c:out value="${pedido.observacion}"/><br>
                                <small><c:out value="${fn:replace(pedido.fechaRevision, 'T', ' ')}"/></small>
                            </c:if>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not pedido.revisado and puedeRevisar}">
                                    <c:url var="revisarUrl" value="/supervision/pedidos/${pedido.pedidoId}/revisar"/>
                                    <form method="post" action="${revisarUrl}" class="form-revision">
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                                        <input name="observacion" maxlength="250" required
                                               placeholder="Observación" aria-label="Observación">
                                        <button type="submit">Revisar</button>
                                    </form>
                                </c:when>
                                <c:when test="${not pedido.revisado}">
                                    <small>Solo OPERADOR</small>
                                </c:when>
                                <c:otherwise>—</c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>

                <c:if test="${empty pedidos}">
                    <tr>
                        <td colspan="7" class="sin-datos">No hay pedidos para mostrar.</td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </section>
</div>
</body>
</html>
