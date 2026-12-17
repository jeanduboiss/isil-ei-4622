package com.isil.edu.pe.pedidos.reportes.exception;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.PedidosNoDisponibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(PedidoNoEncontradoException.class)
  public ProblemDetail pedidoNoEncontrado(PedidoNoEncontradoException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    problem.setTitle("Pedido no encontrado");
    return problem;
  }

  @ExceptionHandler(EstadoRevisionInvalidoException.class)
  public ProblemDetail estadoInvalido(EstadoRevisionInvalidoException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    problem.setTitle("Estado inválido");
    return problem;
  }

  @ExceptionHandler(PedidosNoDisponibleException.class)
  public ProblemDetail pedidosNoDisponible(PedidosNoDisponibleException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
        "El servicio de pedidos no está disponible. Intenta de nuevo en unos minutos.");
    problem.setTitle("Dependencia no disponible");
    return problem;
  }
}
