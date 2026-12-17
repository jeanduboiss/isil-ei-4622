package com.isil.pe.controller;

import com.isil.pe.revision.PedidoRevisionService;
import com.isil.pe.revision.dto.PedidoRevisionDto;
import com.isil.pe.revision.dto.RevisionRequest;
import com.isil.pe.revision.dto.RevisionResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contratos REST de la revisión de pedidos.
 *
 * <ul>
 *   <li>POST /api/v1/pedidos/{id}/revisiones: público por el Gateway.</li>
 *   <li>GET /api/v1/pedidos/revisiones: interno, lo consume Reportes con un cliente HTTP.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoRevisionApiController {

  private final PedidoRevisionService service;

  public PedidoRevisionApiController(PedidoRevisionService service) {
    this.service = service;
  }

  @PostMapping("/{id}/revisiones")
  @ResponseStatus(HttpStatus.CREATED)
  public RevisionResponse revisar(@PathVariable long id, @RequestBody RevisionRequest request) {
    return service.revisar(id, request.observacion());
  }

  @GetMapping("/revisiones")
  public List<PedidoRevisionDto> listar(@RequestParam(required = false) String estado) {
    return service.listar(estado);
  }
}
