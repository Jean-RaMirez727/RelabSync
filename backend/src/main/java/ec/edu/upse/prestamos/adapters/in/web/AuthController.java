package ec.edu.upse.prestamos.adapters.in.web;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ec.edu.upse.prestamos.adapters.config.SecurityConfig;

/**
 * Endpoints de apoyo para el frontend.
 * Login y logout NO están aquí: los atiende Spring Security en /api/auth/login y /api/auth/logout.
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    /** Token CSRF vigente de esta sesión. React lo envía en el encabezado indicado en cada POST/PUT/PATCH/DELETE. */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    /** Usuario de la sesión actual: React lo usa para saber si hay sesión y qué menú mostrar. */
    @GetMapping("/auth/me")
    public Map<String, String> usuarioActual(Authentication auth) {
        return SecurityConfig.datosUsuario(auth);
    }
}
