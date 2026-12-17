package com.isil.pe.revision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.isil.pe.exception.PedidoYaRevisadoException;
import com.isil.pe.revision.dto.PedidoRevisionDto;
import com.isil.pe.revision.dto.RevisionResponse;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Pruebas de integración con base H2 real: commit y rollback de la transacción de revisión.
 */
@SpringBootTest
@ActiveProfiles("test")
class PedidoRevisionIntegrationTest {

  @Autowired
  private PedidoRevisionService revisionService;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @MockitoSpyBean
  private PedidoRevisionJdbcRepository repositorySpy;

  @BeforeEach
  @AfterEach
  void limpiarTablas() {
    jdbcTemplate.update("DELETE FROM pedido_revision");
    jdbcTemplate.update("DELETE FROM pedido");
  }

  @Test
  @DisplayName("Commit real: una revisión válida marca revisado=true y crea una sola fila")
  void confirmaRevisionValida() {
    long pedidoId = crearPedidoPendiente("Ana Torres", "2500.00");

    RevisionResponse respuesta = revisionService.revisar(pedidoId, "  Stock y precio verificados  ");

    assertEquals(pedidoId, respuesta.pedidoId());
    assertTrue(respuesta.revisado());
    assertEquals("Stock y precio verificados", respuesta.observacion());
    assertTrue(consultarRevisado(pedidoId));
    assertEquals(1, contarRevisiones(pedidoId));
  }

  @Test
  @DisplayName("Rollback real: si falla el INSERT de pedido_revision, el UPDATE se revierte")
  void revierteUpdateSiFallaInsert() {
    long pedidoId = crearPedidoPendiente("Luis Ramos", "850.00");
    doThrow(new DataIntegrityViolationException("Fallo forzado en INSERT pedido_revision"))
        .when(repositorySpy).insertarRevision(anyLong(), anyString(), any(LocalDateTime.class));

    assertThrows(DataIntegrityViolationException.class,
        () -> revisionService.revisar(pedidoId, "Revisión que debe revertirse"));

    // El UPDATE sí se ejecutó, pero no quedó confirmado
    verify(repositorySpy).marcarComoRevisado(pedidoId);
    assertFalse(consultarRevisado(pedidoId));
    assertEquals(0, contarRevisiones(pedidoId));
  }

  @Test
  @DisplayName("Rollback real: la restricción UNIQUE rechaza el INSERT y el pedido conserva revisado=false")
  void revierteUpdateSiUniqueRechazaInsert() {
    long pedidoId = crearPedidoPendiente("Rosa Vega", "120.00");
    // Dato inconsistente a propósito: existe una fila de revisión aunque revisado=false
    jdbcTemplate.update(
        "INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision) VALUES (?, ?, ?)",
        pedidoId, "Fila previa", Timestamp.valueOf(LocalDateTime.now()));

    assertThrows(PedidoYaRevisadoException.class,
        () -> revisionService.revisar(pedidoId, "Segunda revisión"));

    assertFalse(consultarRevisado(pedidoId));
    assertEquals(1, contarRevisiones(pedidoId));
  }

  @Test
  @DisplayName("Listado: filtra pendientes y revisados y devuelve nulos en los pendientes")
  void listaConFiltroDeEstado() {
    long pendiente = crearPedidoPendiente("Pendiente SA", "120.00");
    long revisado = crearPedidoPendiente("Revisado SA", "850.00");
    revisionService.revisar(revisado, "Conforme");

    List<PedidoRevisionDto> pendientes = revisionService.listar("PENDIENTE");
    List<PedidoRevisionDto> revisados = revisionService.listar("REVISADO");
    List<PedidoRevisionDto> todos = revisionService.listar(null);

    assertEquals(1, pendientes.size());
    assertEquals(pendiente, pendientes.get(0).pedidoId());
    assertEquals(null, pendientes.get(0).observacion());
    assertEquals(null, pendientes.get(0).fechaRevision());
    assertEquals(1, revisados.size());
    assertEquals("Conforme", revisados.get(0).observacion());
    assertEquals(2, todos.size());
  }

  private long crearPedidoPendiente(String cliente, String total) {
    jdbcTemplate.update("""
        INSERT INTO pedido (cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha)
        VALUES (?, 'LAP-001', 'Laptop', ?, 1, ?, ?)
        """, cliente, total, total, Timestamp.valueOf(LocalDateTime.now()));
    return jdbcTemplate.queryForObject("SELECT MAX(id) FROM pedido", Long.class);
  }

  private boolean consultarRevisado(long pedidoId) {
    return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, pedidoId));
  }

  private int contarRevisiones(long pedidoId) {
    Integer total = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?", Integer.class, pedidoId);
    return total == null ? 0 : total;
  }
}
