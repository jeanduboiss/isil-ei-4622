package com.isil.edu.pe.spedidos.supervision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.isil.edu.pe.spedidos.client.supervision.SupervisionGatewayClient;
import com.isil.edu.pe.spedidos.client.supervision.SupervisionNoDisponibleException;
import com.isil.edu.pe.spedidos.client.supervision.SupervisionSolicitudException;
import com.isil.edu.pe.spedidos.client.supervision.dto.EstadisticasRevisionResponse;
import com.isil.edu.pe.spedidos.client.supervision.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.client.supervision.dto.RevisionResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * El cliente solo usa rutas públicas del Gateway (18080) y traduce los errores HTTP.
 */
class SupervisionGatewayClientTest {

  private MockRestServiceServer servidor;
  private SupervisionGatewayClient cliente;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://gateway.test");
    servidor = MockRestServiceServer.bindTo(builder).build();
    cliente = new SupervisionGatewayClient(builder.build());
  }

  @Test
  @DisplayName("revisar: POST /api/v1/pedidos/{id}/revisiones con la observación en JSON")
  void revisaPorElGateway() {
    servidor.expect(requestTo("http://gateway.test/api/v1/pedidos/8/revisiones"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().json("{\"observacion\":\"Conforme\"}"))
        .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(
            "{\"pedidoId\":8,\"revisado\":true,\"observacion\":\"Conforme\","
                + "\"fechaRevision\":\"2026-12-17T15:00:00\"}"));

    RevisionResponse respuesta = cliente.revisar(8, "Conforme");

    assertEquals(8L, respuesta.getPedidoId());
    servidor.verify();
  }

  @Test
  @DisplayName("revisar: un 409 con ProblemDetail se convierte en mensaje del contrato")
  void traduceElDuplicado() {
    servidor.expect(requestTo("http://gateway.test/api/v1/pedidos/8/revisiones"))
        .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(
            "{\"status\":409,\"detail\":\"El pedido 8 ya fue revisado.\"}"));

    SupervisionSolicitudException error = assertThrows(SupervisionSolicitudException.class,
        () -> cliente.revisar(8, "Otra"));

    assertEquals(409, error.getStatus());
    assertEquals("El pedido 8 ya fue revisado.", error.getMessage());
  }

  @Test
  @DisplayName("listar y resumen: usan /api/v1/reportes y un 503 se vuelve servicio no disponible")
  void consultasDeReportes() {
    servidor.expect(requestTo("http://gateway.test/api/v1/reportes/revisiones?estado=PENDIENTE"))
        .andRespond(withSuccess("[{\"pedidoId\":2,\"cliente\":\"Ana\",\"productoCodigo\":\"LAP-001\","
            + "\"total\":2500.00,\"revisado\":false}]", MediaType.APPLICATION_JSON));
    servidor.expect(requestTo("http://gateway.test/api/v1/reportes/estadisticas/revisiones"))
        .andRespond(withSuccess("{\"totalPedidos\":2,\"totalRevisados\":1,\"totalPendientes\":1,"
            + "\"porcentajeRevisado\":50.0}", MediaType.APPLICATION_JSON));
    servidor.expect(requestTo("http://gateway.test/api/v1/reportes/revisiones"))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    List<PedidoRevisionResponse> pendientes = cliente.listarRevisiones("PENDIENTE");
    EstadisticasRevisionResponse resumen = cliente.obtenerEstadisticas();

    assertEquals(1, pendientes.size());
    assertEquals(50.0, resumen.getPorcentajeRevisado());
    assertThrows(SupervisionNoDisponibleException.class, () -> cliente.listarRevisiones(null));
  }
}
