package com.isil.pe.revision.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fila de la lista de supervisión. Observación y fecha son nulas mientras el pedido está pendiente.
 */
public record PedidoRevisionDto(Long pedidoId, String cliente, String productoCodigo,
                                BigDecimal total, boolean revisado, String observacion,
                                LocalDateTime fechaRevision) {
}
