package com.isil.edu.pe.pedidos.reportes.exception;

/**
 * El parámetro estado no es PENDIENTE ni REVISADO. Se responde con HTTP 400.
 */
public class EstadoRevisionInvalidoException extends RuntimeException {

  public EstadoRevisionInvalidoException() {
    super("El estado debe ser PENDIENTE o REVISADO.");
  }
}
