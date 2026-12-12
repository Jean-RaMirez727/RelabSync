package ec.edu.upse.prestamos.adapters.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;

import ec.edu.upse.prestamos.TestcontainersConfiguration;

@SpringBootTest(classes = ec.edu.upse.prestamos.PrestamosApplication.class)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class) // <--- Solo esto, sin TestPropertySource
class CicloPrestamoWebTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void healthEsPublico() throws Exception {
        mvc.perform(get("/api/health"))
           .andExpect(status().isOk())
           .andExpect(content().string("OK"));
    }

    @Test
    void anonimoNoPuedeVerSolicitudes() throws Exception {
        mvc.perform(get("/api/solicitudes"))
           .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "solicitante1", roles = "SOLICITANTE")
    void solicitantePuedeCrearReserva() throws Exception {
        String requestJson = """
                {
                  "unidadId": 1,
                  "periodo": {
                    "inicio": "2026-12-20T08:00:00",
                    "fin": "2026-12-20T12:00:00"
                  }
                }
                """;

        mvc.perform(post("/api/solicitudes")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.estado").value("PENDIENTE"))
           .andExpect(jsonPath("$.solicitante").value("solicitante1"));
    }

    @Test
    @WithMockUser(username = "laboratorista1", roles = "LABORATORISTA")
    void cicloCompletoDeReserva() throws Exception {
        String requestJson = """
                {
                  "unidadId": 2,
                  "periodo": {
                    "inicio": "2026-12-21T08:00:00",
                    "fin": "2026-12-21T12:00:00"
                  }
                }
                """;

        String respuestaCreacion = mvc.perform(post("/api/solicitudes")
                .with(csrf())
                .with(user("solicitante1").roles("SOLICITANTE"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
           .andExpect(status().isCreated())
           .andReturn().getResponse().getContentAsString();

        Long solicitudId = json.readTree(respuestaCreacion).get("id").asLong();

        mvc.perform(post("/api/solicitudes/" + solicitudId + "/aprobar")
                .with(csrf()))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.estado").value("APROBADA"));

        mvc.perform(post("/api/solicitudes/" + solicitudId + "/entregar")
                .with(csrf()))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.estado").value("ENTREGADA"));

        mvc.perform(post("/api/solicitudes/" + solicitudId + "/devolver")
                .with(csrf()))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.estado").value("DEVUELTA"));
    }

    @Test
    @WithMockUser(username = "laboratorista1", roles = "LABORATORISTA")
    void noSePuedeAprobarUnaSolicitudInexistente() throws Exception {
        mvc.perform(post("/api/solicitudes/9999/aprobar")
                .with(csrf()))
           .andExpect(status().isNotFound())
           .andExpect(jsonPath("$.error").exists());
    }
}