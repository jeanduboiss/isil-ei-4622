package com.isil.pe.controller;

import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoYaRevisadoException;
import com.isil.pe.inventario.InventarioNoDisponibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PedidoApiAdvice {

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
}
