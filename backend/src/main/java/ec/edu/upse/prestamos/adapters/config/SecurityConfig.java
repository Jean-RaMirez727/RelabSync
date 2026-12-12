package ec.edu.upse.prestamos.adapters.config;

import java.io.IOException;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Seguridad de la API REST consumida por React:
 * - Sesión server-side (cookie JSESSIONID), sin tokens en localStorage.
 * - Login/logout por API que responden JSON (no páginas HTML ni redirecciones).
 * - CSRF guardado en la sesión del servidor; React lo obtiene en GET /api/csrf
 *   antes de cada mutación y de nuevo tras login/logout (ambos eventos lo renuevan).
 * - Anónimo -> 401; autenticado sin permiso -> 403 (@PreAuthorize en controladores).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health", "/api/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")   // POST username + password (form-urlencoded)
                .successHandler((req, res, auth) -> escribir(res, HttpStatus.OK, datosUsuario(auth)))
                .failureHandler((req, res, ex) -> escribir(res, HttpStatus.UNAUTHORIZED,
                        Map.of("error", "Usuario o contraseña incorrectos")))
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")          // POST con token CSRF
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
            .exceptionHandling(ex -> ex
                // Sin esto, formLogin redirigiría a una página HTML (302) en vez de responder 401.
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

        return http.build();
    }

    /** {username, rol} del usuario autenticado; el rol se deriva de la autoridad ROLE_xxx. */
    public static Map<String, String> datosUsuario(Authentication auth) {
        String rol = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .findFirst()
                .orElse("");
        return Map.of("username", auth.getName(), "rol", rol);
    }

    /** Escribe un objeto JSON plano {"clave": "valor", ...} escapando comillas y barras. */
    private static void escribir(HttpServletResponse res, HttpStatus status,
                                 Map<String, String> cuerpo) throws IOException {
        String json = cuerpo.entrySet().stream()
                .map(e -> "\"" + escapar(e.getKey()) + "\":\"" + escapar(e.getValue()) + "\"")
                .collect(Collectors.joining(",", "{", "}"));
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(json);
    }

    private static String escapar(String texto) {
        StringBuilder sb = new StringBuilder();
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
