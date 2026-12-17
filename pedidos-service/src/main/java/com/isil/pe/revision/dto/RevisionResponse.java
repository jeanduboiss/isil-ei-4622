package com.isil.pe.revision.dto;

import java.time.LocalDateTime;

/**
 * Respuesta 201 de la revisión de un pedido.
 */
public record RevisionResponse(Long pedidoId, boolean revisado, String observacion,
                               LocalDateTime fechaRevision) {
}
