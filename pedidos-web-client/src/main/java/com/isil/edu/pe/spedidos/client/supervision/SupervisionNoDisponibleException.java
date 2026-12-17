package com.isil.edu.pe.spedidos.client.supervision;

/**
 * El Gateway o un servicio detrás de él no respondió o devolvió un error 5xx.
 */
public class SupervisionNoDisponibleException extends RuntimeException {

  public SupervisionNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
