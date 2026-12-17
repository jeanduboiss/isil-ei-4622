package com.isil.pe.exception;

/**
 * Datos de la revisión no válidos (ID, observación o estado). Se responde con HTTP 400.
 */
public class RevisionInvalidaException extends PedidoException {

  public RevisionInvalidaException(String message) {
    super(message);
  }
}
