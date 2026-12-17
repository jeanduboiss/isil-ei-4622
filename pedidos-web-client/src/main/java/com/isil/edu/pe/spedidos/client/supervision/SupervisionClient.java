package com.isil.edu.pe.spedidos.client.supervision;

import com.isil.edu.pe.spedidos.client.supervision.dto.EstadisticasRevisionResponse;
import com.isil.edu.pe.spedidos.client.supervision.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.client.supervision.dto.RevisionResponse;
import java.util.List;

/**
 * Cliente de la vista de supervisión. Todas las llamadas pasan por el Gateway (18080).
 */
public interface SupervisionClient {

  /** POST /api/v1/pedidos/{id}/revisiones */
  RevisionResponse revisar(long pedidoId, String observacion);

  /** GET /api/v1/reportes/revisiones?estado= (estado vacío o null = todos) */
  List<PedidoRevisionResponse> listarRevisiones(String estado);

  /** GET /api/v1/reportes/estadisticas/revisiones */
  EstadisticasRevisionResponse obtenerEstadisticas();
}
