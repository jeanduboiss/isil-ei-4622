package com.isil.pe.revision;

import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoYaRevisadoException;
import com.isil.pe.exception.RevisionInvalidaException;
import com.isil.pe.revision.dto.PedidoRevisionDto;
import com.isil.pe.revision.dto.RevisionResponse;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Revisión de pedidos con una transacción local en MySQL.
 *
 * <pre>
 * @Transactional
 *   1. UPDATE pedido SET revisado = TRUE WHERE id = ? AND revisado = FALSE
 *   2. INSERT INTO pedido_revision ...
 * commit si ambas terminan bien; rollback ante cualquier RuntimeException
 * </pre>
 *
 * <p>Dentro de la transacción no hay llamadas HTTP a Inventario ni a Reportes y no se
 * toca el stock: revisar solo cambia datos de Pedidos.</p>
 */
@Service
public class PedidoRevisionService {

  static final int MAX_OBSERVACION = 250;

  private final PedidoRevisionJdbcRepository repository;

  public PedidoRevisionService(PedidoRevisionJdbcRepository repository) {
    this.repository = repository;
  }

  /**
   * Marca el pedido como revisado y guarda la observación de forma atómica.
   *
   * @throws RevisionInvalidaException si el ID o la observación no son válidos (400)
   * @throws PedidoNoEncontradoException si el pedido no existe (404)
   * @throws PedidoYaRevisadoException si el pedido ya tiene revisión (409)
   */
  @Transactional
  public RevisionResponse revisar(long pedidoId, String observacion) {
    String texto = validar(pedidoId, observacion);

    int filas = repository.marcarComoRevisado(pedidoId);
    if (filas == 0) {
      if (!repository.existePedido(pedidoId)) {
        throw new PedidoNoEncontradoException(pedidoId);
      }
      throw new PedidoYaRevisadoException(pedidoId);
    }

    // Si este INSERT falla, Spring revierte también el UPDATE anterior
    LocalDateTime fechaRevision = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    try {
      repository.insertarRevision(pedidoId, texto, fechaRevision);
    } catch (DuplicateKeyException e) {
      // uk_pedido_revision_pedido: otra solicitud concurrente ya registró la revisión
      throw new PedidoYaRevisadoException(pedidoId);
    }
    return new RevisionResponse(pedidoId, true, texto, fechaRevision);
  }

  @Transactional(readOnly = true)
  public List<PedidoRevisionDto> listar(String estado) {
    return repository.listar(EstadoRevision.desdeTexto(estado));
  }

  private String validar(long pedidoId, String observacion) {
    if (pedidoId <= 0) {
      throw new RevisionInvalidaException("El ID del pedido debe ser mayor que cero.");
    }
    if (observacion == null || observacion.isBlank()) {
      throw new RevisionInvalidaException("La observación de la revisión es obligatoria.");
    }
    String texto = observacion.trim();
    if (texto.length() > MAX_OBSERVACION) {
      throw new RevisionInvalidaException(
          "La observación no debe superar " + MAX_OBSERVACION + " caracteres.");
    }
    return texto;
  }
}
