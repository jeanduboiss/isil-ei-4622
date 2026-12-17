package com.isil.edu.pe.pedidos.reportes.revision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.pedidos.dto.PedidoRevisionResponse;
import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import com.isil.edu.pe.pedidos.reportes.service.revision.RevisionReporteService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RevisionReporteServiceTest {

  private final PedidosClient pedidosClient = mock(PedidosClient.class);
  private final RevisionReporteService service = new RevisionReporteService(pedidosClient);

  @Test
  @DisplayName("Estadísticas: 1 revisado de 3 pedidos da 33.33 %")
  void calculaTotalesYPorcentaje() {
    when(pedidosClient.listarRevisiones(null)).thenReturn(List.of(
        fila(3L, true), fila(2L, false), fila(1L, false)));

    EstadisticasRevisionDto resumen = service.estadisticas();

    assertEquals(3, resumen.totalPedidos());
    assertEquals(1, resumen.totalRevisados());
    assertEquals(2, resumen.totalPendientes());
    assertEquals(33.33, resumen.porcentajeRevisado());
  }

  @Test
  @DisplayName("Estadísticas: sin pedidos el porcentaje es 0")
  void porcentajeCeroSinPedidos() {
    when(pedidosClient.listarRevisiones(null)).thenReturn(List.of());

    EstadisticasRevisionDto resumen = service.estadisticas();

    assertEquals(0, resumen.totalPedidos());
    assertEquals(0.0, resumen.porcentajeRevisado());
  }

  @Test
  @DisplayName("Listado: el estado se normaliza y se delega a Pedidos; uno inválido se rechaza")
  void validaElEstado() {
    when(pedidosClient.listarRevisiones("PENDIENTE")).thenReturn(List.of(fila(1L, false)));

    assertEquals(1, service.listar(" pendiente ").size());
    verify(pedidosClient).listarRevisiones("PENDIENTE");
    assertThrows(EstadoRevisionInvalidoException.class, () -> service.listar("ANULADO"));
  }

  private PedidoRevisionResponse fila(Long id, boolean revisado) {
    return new PedidoRevisionResponse(id, "Cliente " + id, "LAP-001", new BigDecimal("2500.00"),
        revisado, revisado ? "Conforme" : null, revisado ? LocalDateTime.now() : null);
  }
}
