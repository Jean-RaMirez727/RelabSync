package ec.edu.upse.prestamos.adapters.in.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import ec.edu.upse.prestamos.TestcontainersConfiguration;

/**
 * Seguridad integrada SIN mock-user: login real contra la tabla usuario (PostgreSQL),
 * BCrypt, sesión server-side y CSRF (sin token, inválido, válido y renovación tras login/logout).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SeguridadIntegradaTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    private SesionWeb nuevaSesion() {
        return new SesionWeb(mvc);
    }

    // ---------- login / logout ----------

    @Test
    void loginCorrectoAbreSesionYDevuelveElRol() throws Exception {
        SesionWeb s = nuevaSesion();
        s.login("solicitante1", "password")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("solicitante1"))
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));

        s.get("/api/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));
    }

    @Test
    void loginConClaveIncorrectaDevuelve401() throws Exception {
        nuevaSesion().login("solicitante1", "clave-equivocada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void loginSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/api/auth/login").param("username", "solicitante1").param("password", "password"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutCierraLaSesion() throws Exception {
        SesionWeb s = nuevaSesion();
        s.login("laboratorista1", "password").andExpect(status().isOk());
        s.logout().andExpect(status().isNoContent());
        assertTrue(s.session.isInvalid(), "La sesión del servidor debe quedar invalidada");

        // Una sesión nueva vuelve a ser anónima y obtiene un token CSRF nuevo.
        SesionWeb despues = nuevaSesion();
        despues.get("/api/auth/me").andExpect(status().isUnauthorized());
        assertFalse(despues.csrf().isBlank());
    }

    // ---------- PasswordEncoder ----------

    @Test
    void lasContrasenasSeGuardanConBCryptYNoEnTextoPlano() {
        List<String> hashes = jdbc.queryForList("SELECT password FROM usuario", String.class);
        assertFalse(hashes.isEmpty());
        for (String hash : hashes) {
            assertTrue(hash.startsWith("$2"), "Debe ser un hash BCrypt");
            assertFalse(hash.equals("password"), "Nunca en texto plano");
            assertTrue(encoder.matches("password", hash));
        }
    }

    // ---------- CSRF ----------

    @Test
    void mutacionSinTokenCsrfEsRechazada() throws Exception {
        SesionWeb s = nuevaSesion();
        s.login("solicitante2", "password").andExpect(status().isOk());
        s.postConToken("/api/solicitudes", SesionWeb.nuevaSolicitud(7, 40), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void mutacionConTokenCsrfInvalidoEsRechazada() throws Exception {
        SesionWeb s = nuevaSesion();
        s.login("solicitante2", "password").andExpect(status().isOk());
        s.postConToken("/api/solicitudes", SesionWeb.nuevaSolicitud(7, 41), "token-inventado")
                .andExpect(status().isForbidden());
    }

    @Test
    void mutacionConTokenCsrfValidoEsAceptada() throws Exception {
        SesionWeb s = nuevaSesion();
        s.login("solicitante2", "password").andExpect(status().isOk());
        s.post("/api/solicitudes", SesionWeb.nuevaSolicitud(7, 42))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.solicitante").value("solicitante2"));
    }

    @Test
    void elTokenObtenidoAntesDelLoginDejaDeServirDespues() throws Exception {
        SesionWeb s = nuevaSesion();
        String tokenAnterior = s.csrf();
        s.login("solicitante2", "password").andExpect(status().isOk());

        // El login renueva el token: el anterior ya no vale...
        s.postConToken("/api/solicitudes", SesionWeb.nuevaSolicitud(7, 43), tokenAnterior)
                .andExpect(status().isForbidden());
        // ...y uno pedido de nuevo a /api/csrf sí.
        s.post("/api/solicitudes", SesionWeb.nuevaSolicitud(7, 43))
                .andExpect(status().isCreated());
    }

    @Test
    void healthYCsrfSonPublicos() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(get("/api/csrf")).andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
    }
}
