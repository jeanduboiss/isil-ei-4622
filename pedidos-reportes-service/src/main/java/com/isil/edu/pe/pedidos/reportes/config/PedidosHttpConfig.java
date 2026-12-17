package com.isil.edu.pe.pedidos.reportes.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * RestClient hacia pedidos-service. Por defecto resuelve http://pedidos-service con Eureka y
 * Spring Cloud LoadBalancer; con PEDIDOS_LB=false y PEDIDOS_URL=http://localhost:8085 usa una
 * URL directa.
 *
 * <p>El interceptor de LoadBalancer se agrega solo a este cliente. No se usa un
 * RestClient.Builder con @LoadBalanced porque ese builder también lo toma el cliente de Eureka
 * y sus peticiones al servidor de descubrimiento fallarían ("No instances available").</p>
 */
@Configuration
public class PedidosHttpConfig {

  @Bean("pedidosHttpClient")
  public RestClient pedidosHttpClient(
      LoadBalancerClient loadBalancerClient,
      @Value("${pedidos.api.load-balanced:true}") boolean usarLoadBalancer,
      @Value("${pedidos.api.connect-timeout-ms:2000}") long connectTimeout,
      @Value("${pedidos.api.read-timeout-ms:3000}") long readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofMillis(connectTimeout));
    factory.setReadTimeout(Duration.ofMillis(readTimeout));

    RestClient.Builder builder = RestClient.builder().requestFactory(factory);
    if (usarLoadBalancer) {
      builder.requestInterceptor(new LoadBalancerInterceptor(loadBalancerClient,
          new LoadBalancerRequestFactory(loadBalancerClient)));
    }
    return builder.build();
  }
}
