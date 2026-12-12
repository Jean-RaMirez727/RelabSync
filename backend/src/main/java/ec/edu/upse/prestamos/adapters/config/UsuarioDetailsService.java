package ec.edu.upse.prestamos.adapters.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbc;

    public UsuarioDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return jdbc.query(
                "SELECT username, password, rol, enabled FROM usuario WHERE username = ?",
                rs -> {
                    if (!rs.next()) {
                        throw new UsernameNotFoundException("Usuario " + username + " no encontrado");
                    }
                    return User.withUsername(rs.getString("username"))
                            .password(rs.getString("password"))
                            .roles(rs.getString("rol"))
                            .disabled(!rs.getBoolean("enabled"))
                            .build();
                },
                username);
    }
}