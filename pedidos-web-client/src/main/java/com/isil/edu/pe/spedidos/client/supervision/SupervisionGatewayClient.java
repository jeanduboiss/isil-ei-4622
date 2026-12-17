package com.isil.edu.pe.spedidos.client.supervision;

import com.isil.edu.pe.spedidos.client.supervision.dto.EstadisticasRevisionResponse;
import com.isil.edu.pe.spedidos.client.supervision.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.client.supervision.dto.RevisionRequest;
import com.isil.edu.pe.spedidos.client.supervision.dto.RevisionResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Implementación con RestClient sobre el Gateway. La URL base sale de services.gateway.base-url.
 */
@Component
public class SupervisionGatewayClient implements SupervisionClient {

  private final RestClient http;

  public SupervisionGatewayClient(@Qualifier("pedidosGatewayClient") RestClient http) {
    this.http = http;
  }

  @Override
  public RevisionResponse revisar(long pedidoId, String observacion) {
    try {
      RevisionResponse respuesta = http.post()
          .uri("/api/v1/pedidos/{id}/revisiones", pedidoId)
          .body(new RevisionRequest(observacion))
          .retrieve()
          .body(RevisionResponse.class);
      if (respuesta == null) {
        throw new SupervisionNoDisponibleException(
            "No se confirmó la revisión. Consulta el estado del pedido antes de repetir.", null);
      }
      return respuesta;
    } catch (RestClientResponseException e) {
      throw traducir(e);
    } catch (RestClientException e) {
      // Sin respuesta (timeout o corte): no se repite el POST automáticamente
      throw new SupervisionNoDisponibleException(
          "No se confirmó la revisión. Consulta el estado del pedido antes de repetir.", e);
    }
  }

  @Override
  public List<PedidoRevisionResponse> listarRevisiones(String estado) {
    boolean conFiltro = estado != null && !estado.isBlank();
    try {
      List<PedidoRevisionResponse> lista = http.get()
          .uri(conFiltro ? "/api/v1/reportes/revisiones?estado={estado}" : "/api/v1/reportes/revisiones",
              conFiltro ? new Object[] {estado.trim()} : new Object[0])
          .retrieve()
          .body(new ParameterizedTypeReference<List<PedidoRevisionResponse>>() { });
      return lista == null ? List.of() : lista;
    } catch (RestClientResponseException e) {
      throw traducir(e);
    } catch (RestClientException e) {
      throw noDisponible(e);
    }
  }

  @Override
  public EstadisticasRevisionResponse obtenerEstadisticas() {
    try {
      EstadisticasRevisionResponse resumen = http.get()
          .uri("/api/v1/reportes/estadisticas/revisiones")
          .retrieve()
          .body(EstadisticasRevisionResponse.class);
      if (resumen == null) {
        throw new SupervisionNoDisponibleException("El resumen de revisiones llegó vacío.", null);
      }
      return resumen;
    } catch (RestClientResponseException e) {
      throw traducir(e);
    } catch (RestClientException e) {
      throw noDisponible(e);
    }
  }

  private RuntimeException traducir(RestClientResponseException e) {
    int status = e.getStatusCode().value();
    if (status == 400 || status == 404 || status == 409) {
      return new SupervisionSolicitudException(status, detalle(e));
    }
    return new SupervisionNoDisponibleException(
        "Un servicio de la solución no está disponible (HTTP " + status + ").", e);
  }

  private String detalle(RestClientResponseException e) {
    try {
      ProblemDetail problema = e.getResponseBodyAs(ProblemDetail.class);
      if (problema != null && problema.getDetail() != null && !problema.getDetail().isBlank()) {
        return problema.getDetail();
      }
    } catch (RuntimeException ignorada) {
      // Se usa el mensaje genérico de abajo
    }
    return "La solicitud fue rechazada.";
  }

  private SupervisionNoDisponibleException noDisponible(RestClientException e) {
    return new SupervisionNoDisponibleException(
        "No se pudo contactar al Gateway o a los servicios de reportes.", e);
  }
}
