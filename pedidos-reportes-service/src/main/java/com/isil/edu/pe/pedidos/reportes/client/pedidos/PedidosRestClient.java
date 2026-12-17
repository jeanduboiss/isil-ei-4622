package com.isil.edu.pe.pedidos.reportes.client.pedidos;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.dto.PedidoRevisionResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Implementación con RestClient. La URL base y los tiempos de espera salen de application.properties.
 */
@Component
public class PedidosRestClient implements PedidosClient {

  private final RestClient restClient;
  private final String baseUrl;

  public PedidosRestClient(@Qualifier("pedidosHttpClient") RestClient restClient,
      @Value("${pedidos.api.base-url}") String baseUrl) {
    this.restClient = restClient;
    this.baseUrl = baseUrl;
  }

  @Override
  public List<PedidoRevisionResponse> listarRevisiones(String estado) {
    try {
      List<PedidoRevisionResponse> lista = restClient.get()
          .uri(baseUrl + "/api/v1/pedidos/revisiones" + (estado == null ? "" : "?estado={estado}"),
              estado == null ? new Object[0] : new Object[] {estado})
          .retrieve()
          .body(new ParameterizedTypeReference<List<PedidoRevisionResponse>>() { });
      return lista == null ? List.of() : lista;
    } catch (RestClientResponseException e) {
      throw new PedidosNoDisponibleException(
          "pedidos-service respondió HTTP " + e.getStatusCode().value() + ".", e);
    } catch (RestClientException e) {
      throw new PedidosNoDisponibleException(
          "pedidos-service no está disponible o excedió el tiempo de espera.", e);
    }
  }
}
