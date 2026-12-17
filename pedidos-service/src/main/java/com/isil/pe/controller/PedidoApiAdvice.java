package com.isil.pe.controller;

import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoYaRevisadoException;
import com.isil.pe.inventario.InventarioNoDisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PedidoApiAdvice {

  private static final Logger log = LoggerFactory.getLogger(PedidoApiAdvice.class);

  @ExceptionHandler(PedidoException.class)
  ProblemDetail negocio(PedidoException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler(InventarioNoDisponibleException.class)
  ProblemDetail inventario(InventarioNoDisponibleException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
        "Inventario no disponible; si se inició una reserva, comprobar su resultado antes de repetir.");
  }


  @ExceptionHandler(PedidoNoEncontradoException.class)
  ProblemDetail noEncontrado(PedidoNoEncontradoException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    problem.setTitle("Pedido no encontrado");
    return problem;
  }

  @ExceptionHandler(PedidoYaRevisadoException.class)
  ProblemDetail yaRevisado(PedidoYaRevisadoException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    problem.setTitle("Pedido ya revisado");
    return problem;
  }

  @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
  ProblemDetail solicitudMalFormada(Exception e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
        "La solicitud no tiene el formato esperado.");
  }

  /**
   * Fallo de base de datos: la transacción local ya se revirtió. No se expone el detalle técnico.
   */
  @ExceptionHandler(DataAccessException.class)
  ProblemDetail baseDeDatos(DataAccessException e) {
    log.error("Fallo de base de datos; la transacción local se revirtió.", e);
    return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
        "No se pudo completar la operación en la base de datos de Pedidos. Los cambios locales se revirtieron.");
  }
}
