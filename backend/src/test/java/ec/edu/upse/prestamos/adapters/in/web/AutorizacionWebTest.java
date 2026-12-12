package ec.edu.upse.prestamos.adapters.in.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import ec.edu.upse.prestamos.TestcontainersConfiguration;

/**
 * Autorización con usuario simulado (mock-user): 401, 403 por perfil, permisos correctos y
 * aislamiento de solicitudes propias. NO prueba login real, hashing ni persistencia de usuarios
 * (eso lo hace SeguridadIntegradaTest).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AutorizacionWebTest {

    @Autowired MockMvc mvc;

    private static final RequestPostProcessor ANA = user("solicitante1").roles("SOLICITANTE");
    private static final RequestPostProcessor LUIS = user("solicitante2").roles("SOLICITANTE");
    private static final RequestPostProcessor LAB = user("laboratorista1").roles("LABORATORISTA");

    private long crearComo(RequestPostProcessor quien, long unidadId, int dias) throws Exception {
        String cuerpo = mvc.perform(post("/api/solicitudes").with(quien).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(SesionWeb.nuevaSolicitud(unidadId, dias)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return SesionWeb.idDe(cuerpo);
    }

    // ---------- 401: anónimo ----------

    @Test
    void anonimoRecibe401EnCatalogoYSolicitudes() throws Exception {
        mvc.perform(get("/api/unidades")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/solicitudes/mias")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    // ---------- 403: perfil equivocado ----------

    @Test
    void solicitanteNoPuedeAprobarNiEntregar() throws Exception {
        mvc.perform(post("/api/solicitudes/1/aprobar").with(ANA).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/solicitudes/1/entregar").with(ANA).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/api/solicitudes").with(ANA)).andExpect(status().isForbidden());
    }

    @Test
    void solicitanteNoPuedeAdministrarElCatalogo() throws Exception {
        mvc.perform(post("/api/unidades").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"X-1\",\"nombre\":\"X\",\"categoria\":\"X\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void laboratoristaNoPuedeCrearSolicitudes() throws Exception {
        mvc.perform(post("/api/solicitudes").with(LAB).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(SesionWeb.nuevaSolicitud(1, 30)))
                .andExpect(status().isForbidden());
    }

    // ---------- permisos correctos ----------

    @Test
    void laboratoristaListaTodasYAmbosVenElCatalogo() throws Exception {
        mvc.perform(get("/api/solicitudes").with(LAB)).andExpect(status().isOk());
        mvc.perform(get("/api/unidades").with(LAB)).andExpect(status().isOk());
        mvc.perform(get("/api/unidades").with(ANA)).andExpect(status().isOk());
    }

    // ---------- aislamiento de solicitudes propias ----------

    @Test
    void unSolicitanteNoVeNiCancelaSolicitudesAjenas() throws Exception {
        long deAna = crearComo(ANA, 1, 31);

        mvc.perform(get("/api/solicitudes/mias/" + deAna).with(LUIS)).andExpect(status().isNotFound());
        mvc.perform(post("/api/solicitudes/mias/" + deAna + "/cancelar").with(LUIS).with(csrf()))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/solicitudes/mias/" + deAna).with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitante").value("solicitante1"));
    }

    @Test
    void listarMiasSoloDevuelveLasPropias() throws Exception {
        crearComo(ANA, 1, 32);
        crearComo(LUIS, 1, 33);
        mvc.perform(get("/api/solicitudes/mias").with(LUIS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].solicitante", everyItem(is("solicitante2"))));
    }

    @Test
    void elSolicitanteSaleDeLaSesionNuncaDelJson() throws Exception {
        String cuerpoConIntruso = """
                {"unidadId": 1, "solicitante": "solicitante2",
                 "periodo": {"inicio": "2031-01-10T08:00:00", "fin": "2031-01-10T12:00:00"}}
                """;
        mvc.perform(post("/api/solicitudes").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpoConIntruso))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.solicitante").value("solicitante1"));
    }

    // ---------- errores claros ----------

    @Test
    void periodoInvalidoDevuelve400ConMensaje() throws Exception {
        String invertido = """
                {"unidadId": 1, "periodo": {"inicio": "2031-01-10T12:00:00", "fin": "2031-01-10T08:00:00"}}
                """;
        mvc.perform(post("/api/solicitudes").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(invertido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("inicio")));
    }

    @Test
    void transicionInvalidaDevuelve409() throws Exception {
        long id = crearComo(ANA, 4, 34);
        mvc.perform(post("/api/solicitudes/" + id + "/devolver").with(LAB).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("Transición inválida")));
    }

    @Test
    void unidadFueraDeServicioNoSeReserva() throws Exception {
        // LAP-003 (id 3) está fuera de servicio en V2__catalogo_demo.sql
        mvc.perform(post("/api/solicitudes").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(SesionWeb.nuevaSolicitud(3, 35)))
                .andExpect(status().isConflict());
    }
}
