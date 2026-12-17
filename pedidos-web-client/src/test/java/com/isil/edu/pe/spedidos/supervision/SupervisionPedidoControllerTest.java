package com.isil.edu.pe.spedidos.supervision;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.isil.edu.pe.spedidos.client.supervision.SupervisionClient;
import com.isil.edu.pe.spedidos.client.supervision.SupervisionNoDisponibleException;
import com.isil.edu.pe.spedidos.client.supervision.SupervisionSolicitudException;
import com.isil.edu.pe.spedidos.client.supervision.dto.RevisionResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Vista de supervisión: roles, CSRF, PRG ante éxito y mensajes ante error.
 * El cliente del Gateway se reemplaza por un mock; no se abre ninguna conexión.
 */
@SpringBootTest
@ActiveProfiles("test")
class SupervisionPedidoControllerTest {

  @Autowired
  private WebApplicationContext context;

  @MockitoBean
  private SupervisionClient supervisionClient;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  @Test
  @DisplayName("OPERADOR con CSRF: la revisión válida redirige (PRG) a la lista")
  void revisionValidaRedirige() throws Exception {
    RevisionResponse respuesta = new RevisionResponse();
    respuesta.setPedidoId(5L);
    respuesta.setRevisado(true);
    when(supervisionClient.revisar(5L, "Conforme")).thenReturn(respuesta);

    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", "Conforme"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/supervision/pedidos?revisado=5"))
        .andExpect(flash().attributeExists("exito"));
  }

  @Test
  @DisplayName("Sin CSRF o con rol CONSULTA el POST se rechaza con 403 y no llama al Gateway")
  void rechazaSinCsrfOSinRol() throws Exception {
    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("operador").roles("OPERADOR"))
            .param("observacion", "Conforme"))
        .andExpect(status().isForbidden());

    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("consulta").roles("CONSULTA")).with(csrf())
            .param("observacion", "Conforme"))
        .andExpect(status().isForbidden());

    verify(supervisionClient, never()).revisar(anyLong(), anyString());
  }

  @Test
  @DisplayName("Un 409 del Gateway se muestra como mensaje comprensible, sin traza técnica")
  void mensajeDeDuplicado() throws Exception {
    when(supervisionClient.revisar(5L, "Otra"))
        .thenThrow(new SupervisionSolicitudException(409, "El pedido 5 ya fue revisado."));
    when(supervisionClient.listarRevisiones("")).thenReturn(List.of());

    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", "Otra"))
        .andExpect(status().isConflict())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("error", "El pedido 5 ya fue revisado."));
  }

  @Test
  @DisplayName("Si el Gateway no responde, la lista responde 503 con aviso")
  void listaConServicioCaido() throws Exception {
    when(supervisionClient.obtenerEstadisticas())
        .thenThrow(new SupervisionNoDisponibleException("Gateway caído", null));

    mockMvc.perform(get("/supervision/pedidos").with(user("consulta").roles("CONSULTA")))
        .andExpect(status().isServiceUnavailable())
        .andExpect(model().attribute("servicioDisponible", false));
  }
}
