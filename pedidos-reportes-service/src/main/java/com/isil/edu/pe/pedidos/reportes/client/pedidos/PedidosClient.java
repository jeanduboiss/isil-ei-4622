package com.isil.edu.pe.pedidos.reportes.client.pedidos;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.dto.PedidoRevisionResponse;
import java.util.List;

/**
 * Cliente HTTP hacia pedidos-service. Reportes no lee las tablas de revisión de MySQL.
 */
public interface PedidosClient {

  /**
   * GET /api/v1/pedidos/revisiones de pedidos-service.
   *
   * @param estado PENDIENTE, REVISADO o null para todos
   * @throws PedidosNoDisponibleException si Pedidos no responde o devuelve un error
   */
  List<PedidoRevisionResponse> listarRevisiones(String estado);
}
