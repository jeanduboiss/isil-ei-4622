package com.isil.pe.exception;

/**
 * El pedido solicitado no existe en la base de datos de Pedidos. Se responde con HTTP 404.
 */
public class PedidoNoEncontradoException extends RuntimeException {

  public PedidoNoEncontradoException(long pedidoId) {
    super("No existe el pedido con ID " + pedidoId + ".");
  }
}
