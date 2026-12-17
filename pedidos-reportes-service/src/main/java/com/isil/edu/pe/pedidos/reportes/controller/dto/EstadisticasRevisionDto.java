package com.isil.edu.pe.pedidos.reportes.controller.dto;

/**
 * Resumen de revisiones. porcentajeRevisado va de 0 a 100 y es 0 si no hay pedidos.
 */
public record EstadisticasRevisionDto(long totalPedidos, long totalRevisados, long totalPendientes,
                                      double porcentajeRevisado) {
}
