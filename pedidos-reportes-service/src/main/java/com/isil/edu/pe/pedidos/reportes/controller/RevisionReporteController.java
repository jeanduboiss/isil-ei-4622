package com.isil.edu.pe.pedidos.reportes.controller;

import com.isil.edu.pe.pedidos.reportes.client.pedidos.dto.PedidoRevisionResponse;
import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.service.revision.RevisionReporteService;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consultas de revisión. El Gateway las publica como /api/v1/reportes/revisiones y
 * /api/v1/reportes/estadisticas/revisiones (RewritePath hacia este controlador).
 */
@RestController
@RequestMapping("/api/v1/pedidos")
public class RevisionReporteController {

  private final RevisionReporteService service;

  public RevisionReporteController(RevisionReporteService service) {
    this.service = service;
  }

  @GetMapping(value = "/revisiones", produces = MediaType.APPLICATION_JSON_VALUE)
  public List<PedidoRevisionResponse> listarRevisiones(@RequestParam(required = false) String estado) {
    return service.listar(estado);
  }

  @GetMapping(value = "/estadisticas/revisiones", produces = MediaType.APPLICATION_JSON_VALUE)
  public EstadisticasRevisionDto estadisticasRevisiones() {
    return service.estadisticas();
  }
}
