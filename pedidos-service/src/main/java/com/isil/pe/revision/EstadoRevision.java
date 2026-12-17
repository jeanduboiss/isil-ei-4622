package com.isil.pe.revision;

import com.isil.pe.exception.RevisionInvalidaException;

/**
 * Filtro permitido en la consulta de revisiones. Si no se envía, se listan todos los pedidos.
 */
public enum EstadoRevision {
  PENDIENTE(false),
  REVISADO(true);

  private final boolean revisado;

  EstadoRevision(boolean revisado) {
    this.revisado = revisado;
  }

  public boolean esRevisado() {
    return revisado;
  }

  /**
   * Convierte el texto recibido en el parámetro estado.
   *
   * @param texto valor del parámetro; null significa sin filtro
   * @return el estado o null cuando no hay filtro
   * @throws RevisionInvalidaException si el texto no es PENDIENTE ni REVISADO
   */
  public static EstadoRevision desdeTexto(String texto) {
    if (texto == null) {
      return null;
    }
    try {
      return EstadoRevision.valueOf(texto.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      throw new RevisionInvalidaException(
          "El estado debe ser PENDIENTE o REVISADO.");
    }
  }
}
