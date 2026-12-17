package com.isil.edu.pe.spedidos.client.supervision;

/**
 * El Gateway respondió 400, 404 o 409. El mensaje viene del contrato y es seguro mostrarlo.
 */
public class SupervisionSolicitudException extends RuntimeException {

  private final int status;

  public SupervisionSolicitudException(int status, String message) {
    super(message);
    this.status = status;
  }

  public int getStatus() {
    return status;
  }
}
