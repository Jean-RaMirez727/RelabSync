package ec.edu.upse.prestamos.adapters.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import ec.edu.upse.prestamos.TestcontainersConfiguration;

/**
 * Smoke integrado: health + ciclo reserva -> aprobación -> entrega -> devolución
 * con login real de dos perfiles, CSRF real y PostgreSQL de prueba (Testcontainers).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SmokeIntegradoTest {

    @Autowired MockMvc mvc;

    @Test
    void healthResponde() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(content().string("OK"));
    }

    @Test
    void cicloCompletoConLoginReal() throws Exception {
        SesionWeb solicitante = new SesionWeb(mvc);
        SesionWeb laboratorista = new SesionWeb(mvc);
        solicitante.login("solicitante1", "password").andExpect(status().isOk());
        laboratorista.login("laboratorista1", "password").andExpect(status().isOk());

        // PRO-002 (id 5)
        long id = solicitante.id(solicitante.post("/api/solicitudes", SesionWeb.nuevaSolicitud(5, 60))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE")));

        laboratorista.post("/api/solicitudes/" + id + "/aprobar", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"));
        laboratorista.post("/api/solicitudes/" + id + "/entregar", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ENTREGADA"));
        laboratorista.post("/api/solicitudes/" + id + "/devolver", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("DEVUELTA"));

        solicitante.get("/api/solicitudes/mias/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTA"))
                .andExpect(jsonPath("$.entregadaEn").exists())
                .andExpect(jsonPath("$.devueltaEn").exists());
    }
}
