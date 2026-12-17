package com.isil.edu.pe.pedidos.reportes.revision;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.pedidos.PedidosNoDisponibleException;
import com.isil.edu.pe.pedidos.reportes.client.pedidos.dto.PedidoRevisionResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Contrato HTTP de Reportes: 200 con datos, 400 por estado inválido y 503 sin Pedidos.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
@AutoConfigureMockMvc
class RevisionReporteApiTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private PedidosClient pedidosClient;

  @Test
  @DisplayName("GET revisiones responde 200 y respeta el filtro")
  void listaRevisiones() throws Exception {
    when(pedidosClient.listarRevisiones("REVISADO")).thenReturn(List.of(
        new PedidoRevisionResponse(7L, "Ana Torres", "LAP-001", new BigDecimal("2500.00"),
            true, "Conforme", LocalDateTime.of(2026, 12, 17, 15, 0))));

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "REVISADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].pedidoId").value(7))
        .andExpect(jsonPath("$[0].observacion").value("Conforme"));
  }

  @Test
  @DisplayName("GET revisiones con estado inválido responde 400")
  void estadoInvalido() throws Exception {
    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "ANULADO"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("Si Pedidos no está disponible, las dos consultas responden 503")
  void pedidosNoDisponible() throws Exception {
    when(pedidosClient.listarRevisiones(null))
        .thenThrow(new PedidosNoDisponibleException("sin conexión", new RuntimeException()));

    mockMvc.perform(get("/api/v1/pedidos/revisiones"))
        .andExpect(status().isServiceUnavailable());
    mockMvc.perform(get("/api/v1/pedidos/estadisticas/revisiones"))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  @DisplayName("GET estadísticas responde totales y porcentaje")
  void estadisticas() throws Exception {
    when(pedidosClient.listarRevisiones(null)).thenReturn(List.of(
        new PedidoRevisionResponse(2L, "A", "MON-001", new BigDecimal("850.00"), true, "Ok", LocalDateTime.now()),
        new PedidoRevisionResponse(1L, "B", "TEC-001", new BigDecimal("120.00"), false, null, null)));

    mockMvc.perform(get("/api/v1/pedidos/estadisticas/revisiones"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalPedidos").value(2))
        .andExpect(jsonPath("$.totalRevisados").value(1))
        .andExpect(jsonPath("$.totalPendientes").value(1))
        .andExpect(jsonPath("$.porcentajeRevisado").value(50.0));
  }
}
