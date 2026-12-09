package comercio.ecomercio.config;

import comercio.ecomercio.controller.AuthController;
import comercio.ecomercio.entity.Usuario;
import comercio.ecomercio.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AutorizacionHelper {

    private final UsuarioRepository usuarioRepository;

    public AutorizacionHelper(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario exigirAdmin(HttpSession session) {
        Long idUsuario = extraerUsuarioId(session);
        if (idUsuario == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debés iniciar sesión.");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida."));

        if (!"ADMIN".equalsIgnoreCase(usuario.getRol())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrador puede realizar esta acción.");
        }

        return usuario;
    }

    private Long extraerUsuarioId(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object idObj = session.getAttribute(AuthController.SESSION_USUARIO_ID);
        if (idObj == null) {
            return null;
        }
        if (idObj instanceof Long idLong) {
            return idLong;
        }
        if (idObj instanceof Number num) {
            return num.longValue();
        }
        return Long.valueOf(idObj.toString());
    }
}
