package com.isil.edu.pe.pedidos.reportes;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Sin Eureka en las pruebas: así no se desregistra la instancia real que esté en ejecución
@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
class PedidosReportesServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
