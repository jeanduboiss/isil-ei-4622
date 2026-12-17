package com.isil.pe.revision;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Contrato HTTP de la revisión: 201, 400, 404 y 409, con MockMvc sobre H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PedidoRevisionApiContractTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @BeforeEach
  @AfterEach
  void limpiarTablas() {
    jdbcTemplate.update("DELETE FROM pedido_revision");
    jdbcTemplate.update("DELETE FROM pedido");
  }

  @Test
  @DisplayName("POST revisión válida responde 201 con el DTO y la segunda responde 409")
  void revisaUnaVezYRechazaElDuplicado() throws Exception {
    long id = crearPedido();

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", id)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Conforme\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.pedidoId").value(id))
        .andExpect(jsonPath("$.revisado").value(true))
        .andExpect(jsonPath("$.observacion").value("Conforme"))
        .andExpect(jsonPath("$.fechaRevision").exists());

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", id)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Otra observación\"}"))
        .andExpect(status().isConflict());

    Integer filas = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?", Integer.class, id);
    org.junit.jupiter.api.Assertions.assertEquals(1, filas);
    org.junit.jupiter.api.Assertions.assertEquals("Conforme", jdbcTemplate.queryForObject(
        "SELECT observacion FROM pedido_revision WHERE pedido_id = ?", String.class, id));
  }

  @Test
  @DisplayName("Validaciones: observación vacía 400, ID inexistente 404, ID no positivo 400")
  void validaDatosDeEntrada() throws Exception {
    long id = crearPedido();

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", id)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"   \"}"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", 999999)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Conforme\"}"))
        .andExpect(status().isNotFound());

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", 0)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Conforme\"}"))
        .andExpect(status().isBadRequest());

    Integer filas = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pedido_revision", Integer.class);
    org.junit.jupiter.api.Assertions.assertEquals(0, filas);
  }

  @Test
  @DisplayName("GET revisiones: filtra por estado y rechaza un estado inválido con 400")
  void consultaFiltrada() throws Exception {
    long pendiente = crearPedido();
    long revisado = crearPedido();
    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", revisado)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Conforme\"}"))
        .andExpect(status().isCreated());

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "PENDIENTE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].pedidoId").value(pendiente))
        .andExpect(jsonPath("$[0].revisado").value(false))
        .andExpect(jsonPath("$[0].observacion").doesNotExist());

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "REVISADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].pedidoId").value(revisado))
        .andExpect(jsonPath("$[0].observacion").value("Conforme"));

    mockMvc.perform(get("/api/v1/pedidos/revisiones"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)));

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "ANULADO"))
        .andExpect(status().isBadRequest());
  }

  private long crearPedido() {
    jdbcTemplate.update("""
        INSERT INTO pedido (cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha)
        VALUES ('Cliente Prueba', 'MON-001', 'Monitor', 850.00, 1, 850.00, ?)
        """, Timestamp.valueOf(LocalDateTime.now()));
    return jdbcTemplate.queryForObject("SELECT MAX(id) FROM pedido", Long.class);
  }
}
