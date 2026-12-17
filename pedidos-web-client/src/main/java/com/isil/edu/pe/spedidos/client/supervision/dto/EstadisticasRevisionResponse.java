package com.isil.edu.pe.spedidos.client.supervision.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * Resumen de revisiones (GET /api/v1/reportes/estadisticas/revisiones por el Gateway).
 */
@Getter
@Setter
public class EstadisticasRevisionResponse {

  private long totalPedidos;
  private long totalRevisados;
  private long totalPendientes;
  private double porcentajeRevisado;
}
