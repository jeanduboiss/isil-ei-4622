package com.isil.edu.pe.pedidos.reportes.client.pedidos;

/**
 * pedidos-service no respondió o falló. Reportes lo traduce a HTTP 503.
 */
public class PedidosNoDisponibleException extends RuntimeException {

  public PedidosNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
