package com.isil.edu.pe.pedidos.reportes.service.revision;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.pedidos.dto.PedidoRevisionResponse;
import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Consultas de revisión de Reportes. Los datos se obtienen de pedidos-service por HTTP;
 * este servicio no escribe ni lee las tablas de revisión.
 */
@Service
public class RevisionReporteService {

  private final PedidosClient pedidosClient;

  public RevisionReporteService(PedidosClient pedidosClient) {
    this.pedidosClient = pedidosClient;
  }

  public List<PedidoRevisionResponse> listar(String estado) {
    return pedidosClient.listarRevisiones(normalizar(estado));
  }

  /**
   * Calcula los totales sobre la lista completa (sin filtro) que entrega Pedidos.
   */
  public EstadisticasRevisionDto estadisticas() {
    List<PedidoRevisionResponse> todos = pedidosClient.listarRevisiones(null);
    long total = todos.size();
    long revisados = todos.stream().filter(PedidoRevisionResponse::revisado).count();
    long pendientes = total - revisados;
    double porcentaje = total == 0 ? 0.0
        : BigDecimal.valueOf(revisados * 100.0 / total).setScale(2, RoundingMode.HALF_UP).doubleValue();
    return new EstadisticasRevisionDto(total, revisados, pendientes, porcentaje);
  }

  private String normalizar(String estado) {
    if (estado == null) {
      return null;
    }
    String valor = estado.trim().toUpperCase();
    if (!valor.equals("PENDIENTE") && !valor.equals("REVISADO")) {
      throw new EstadoRevisionInvalidoException();
    }
    return valor;
  }
}
