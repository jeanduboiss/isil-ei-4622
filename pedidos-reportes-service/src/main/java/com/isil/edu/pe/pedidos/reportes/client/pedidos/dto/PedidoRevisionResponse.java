package com.isil.edu.pe.pedidos.reportes.client.pedidos.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO propio de Reportes para la lista de revisiones que entrega pedidos-service.
 * No comparte clases con Pedidos: solo el contrato JSON.
 */
public record PedidoRevisionResponse(Long pedidoId, String cliente, String productoCodigo,
                                     BigDecimal total, boolean revisado, String observacion,
                                     LocalDateTime fechaRevision) {
}
