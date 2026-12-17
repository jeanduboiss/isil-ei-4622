package com.isil.edu.pe.pedidos.reportes.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * RestClient hacia pedidos-service. Por defecto resuelve http://pedidos-service con Eureka y
 * LoadBalancer; con PEDIDOS_LB=false y PEDIDOS_URL=http://localhost:8085 usa una URL directa.
 */
@Configuration
public class PedidosHttpConfig {

  @Bean
  @LoadBalanced
  public RestClient.Builder pedidosLoadBalancedBuilder() {
    return RestClient.builder();
  }

  @Bean("pedidosHttpClient")
  public RestClient pedidosHttpClient(
      @LoadBalanced RestClient.Builder balanceado,
      @Value("${pedidos.api.load-balanced:true}") boolean usarLoadBalancer,
      @Value("${pedidos.api.connect-timeout-ms:2000}") long connectTimeout,
      @Value("${pedidos.api.read-timeout-ms:3000}") long readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofMillis(connectTimeout));
    factory.setReadTimeout(Duration.ofMillis(readTimeout));
    RestClient.Builder builder = usarLoadBalancer ? balanceado : RestClient.builder();
    return builder.requestFactory(factory).build();
  }
}
