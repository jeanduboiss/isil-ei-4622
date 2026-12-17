package com.isil.edu.pe.spedidos.client.supervision.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * Fila de la lista de supervisión (GET /api/v1/reportes/revisiones por el Gateway).
 * Usa getters JavaBean para que EL de la JSP pueda leer cada propiedad.
 */
@Getter
@Setter
public class PedidoRevisionResponse {

  private Long pedidoId;
  private String cliente;
  private String productoCodigo;
  private BigDecimal total;
  private boolean revisado;
  private String observacion;
  private LocalDateTime fechaRevision;
}
