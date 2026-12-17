package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.client.supervision.SupervisionClient;
import com.isil.edu.pe.spedidos.client.supervision.SupervisionNoDisponibleException;
import com.isil.edu.pe.spedidos.client.supervision.SupervisionSolicitudException;
import com.isil.edu.pe.spedidos.client.supervision.dto.RevisionResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Vista de supervisión. Web no consulta MySQL ni modifica inventario: todo va por el Gateway.
 * El POST aplica Post/Redirect/Get ante éxito y muestra mensajes comprensibles ante error.
 */
@Controller
@RequestMapping("/supervision/pedidos")
public class SupervisionPedidoController {

  private static final Logger log = LoggerFactory.getLogger(SupervisionPedidoController.class);
  private static final String VISTA = "supervision-pedidos";

  private final SupervisionClient supervisionClient;

  public SupervisionPedidoController(SupervisionClient supervisionClient) {
    this.supervisionClient = supervisionClient;
  }

  @GetMapping
  public String ver(@RequestParam(name = "estado", defaultValue = "") String estado,
      Model model, Authentication authentication, HttpServletResponse response) {
    cargarVista(model, estado, authentication, response);
    return VISTA;
  }

  @PostMapping("/{id}/revisar")
  public String revisar(@PathVariable("id") String id,
      @RequestParam(name = "observacion", defaultValue = "") String observacion,
      Model model, Authentication authentication, HttpServletResponse response,
      RedirectAttributes redirectAttributes) {
    try {
      long pedidoId = convertirId(id);
      RevisionResponse revision = supervisionClient.revisar(pedidoId, observacion);
      redirectAttributes.addFlashAttribute("exito",
          "Pedido " + revision.getPedidoId() + " revisado correctamente.");
      redirectAttributes.addAttribute("revisado", revision.getPedidoId());
      return "redirect:/supervision/pedidos";
    } catch (SupervisionSolicitudException e) {
      return mostrarError(model, authentication, response,
          HttpStatus.valueOf(e.getStatus()), e.getMessage());
    } catch (SupervisionNoDisponibleException e) {
      log.warn("Revisión sin confirmar para el pedido {}: {}", id, e.getMessage());
      return mostrarError(model, authentication, response,
          HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }
  }

  private long convertirId(String id) {
    try {
      return Long.parseLong(id.trim());
    } catch (NumberFormatException e) {
      throw new SupervisionSolicitudException(400,
          "El ID del pedido debe ser un número mayor que cero.");
    }
  }

  private String mostrarError(Model model, Authentication authentication,
      HttpServletResponse response, HttpStatus status, String mensaje) {
    response.setStatus(status.value());
    model.addAttribute("error", mensaje);
    cargarVista(model, "", authentication, response);
    return VISTA;
  }

  private void cargarVista(Model model, String estado, Authentication authentication,
      HttpServletResponse response) {
    String filtro = estado == null ? "" : estado.trim().toUpperCase();
    model.addAttribute("estado", filtro);
    model.addAttribute("puedeRevisar", esOperador(authentication));
    try {
      model.addAttribute("estadisticas", supervisionClient.obtenerEstadisticas());
      model.addAttribute("pedidos", supervisionClient.listarRevisiones(filtro));
      model.addAttribute("servicioDisponible", true);
    } catch (SupervisionNoDisponibleException e) {
      if (response.getStatus() == HttpStatus.OK.value()) {
        response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      }
      model.addAttribute("pedidos", List.of());
      model.addAttribute("servicioDisponible", false);
      model.addAttribute("avisoServicio", e.getMessage());
    } catch (SupervisionSolicitudException e) {
      if (response.getStatus() == HttpStatus.OK.value()) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
      }
      model.addAttribute("pedidos", List.of());
      model.addAttribute("servicioDisponible", true);
      model.addAttribute("error", "El estado debe ser PENDIENTE o REVISADO.");
    }
  }

  private boolean esOperador(Authentication authentication) {
    return authentication != null && authentication.getAuthorities().stream()
        .anyMatch(a -> "ROLE_OPERADOR".equals(a.getAuthority()));
  }
}
