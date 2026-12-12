package ec.edu.upse.prestamos.adapters.in.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.jayway.jsonpath.JsonPath;

/**
 * Simula lo que hará React: una sesión (cookie) que obtiene el token CSRF de /api/csrf
 * antes de cada petición que cambia estado, y hace login/logout reales.
 */
class SesionWeb {

    static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final MockMvc mvc;
    final MockHttpSession session = new MockHttpSession();

    SesionWeb(MockMvc mvc) {
        this.mvc = mvc;
    }

    /** GET /api/csrf: token vigente para esta sesión. */
    String csrf() throws Exception {
        String cuerpo = mvc.perform(MockMvcRequestBuilders.get("/api/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    ResultActions login(String usuario, String clave) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").session(session)
                .header("X-CSRF-TOKEN", csrf())
                .param("username", usuario)
                .param("password", clave));
    }

    ResultActions logout() throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/auth/logout").session(session).header("X-CSRF-TOKEN", csrf()));
    }

    /** POST con un token CSRF recién obtenido. */
    ResultActions post(String url, String cuerpoJson) throws Exception {
        return postConToken(url, cuerpoJson, csrf());
    }

    ResultActions postConToken(String url, String cuerpoJson, String token) throws Exception {
        MockHttpServletRequestBuilder req = MockMvcRequestBuilders.post(url).session(session);
        if (token != null) {
            req.header("X-CSRF-TOKEN", token);
        }
        if (cuerpoJson != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(cuerpoJson);
        }
        return mvc.perform(req);
    }

    ResultActions get(String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url).session(session));
    }

    long id(ResultActions resultado) throws Exception {
        return idDe(resultado.andReturn().getResponse().getContentAsString());
    }

    /** Extrae "id" de una respuesta JSON. */
    static long idDe(String cuerpoJson) {
        Number id = JsonPath.read(cuerpoJson, "$.id");
        return id.longValue();
    }

    /** Cuerpo para crear una solicitud de 4 horas que empieza dentro de "dias" días. */
    static String nuevaSolicitud(long unidadId, int dias) {
        LocalDateTime inicio = LocalDateTime.now().plusDays(dias).withHour(8).withMinute(0).withSecond(0).withNano(0);
        return """
                {"unidadId": %d, "periodo": {"inicio": "%s", "fin": "%s"}}
                """.formatted(unidadId, ISO.format(inicio), ISO.format(inicio.plusHours(4)));
    }
}
