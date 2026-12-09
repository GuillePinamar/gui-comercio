package comercio.ecomercio.controller;

import comercio.ecomercio.dto.ActualizarPerfilRequest;
import comercio.ecomercio.dto.LoginRequest;
import comercio.ecomercio.dto.RegistroRequest;
import comercio.ecomercio.dto.UsuarioResponse;
import comercio.ecomercio.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:8080")
public class AuthController {

    public static final String SESSION_USUARIO_ID = "USUARIO_ID";

    private final AuthService authServicio;

    public AuthController(AuthService authServicio) {
        this.authServicio = authServicio;
    }

    @GetMapping("/sesion")
    public ResponseEntity<UsuarioResponse> obtenerSesion(HttpSession session) {
        Long idUsuario = extraerUsuarioId(session);
        if (idUsuario == null) {
            return ResponseEntity.ok(null);
        }
        return ResponseEntity.ok(authServicio.obtenerPerfilPorId(idUsuario));
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest request, HttpSession session) {
        UsuarioResponse creado = authServicio.registrar(request);
        session.setAttribute(SESSION_USUARIO_ID, creado.idUsuario());
        return creado;
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        UsuarioResponse usuario = authServicio.login(request);
        session.setAttribute(SESSION_USUARIO_ID, usuario.idUsuario());
        return usuario;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpSession session) {
        session.invalidate();
    }

    private Long extraerUsuarioId(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object idObj = session.getAttribute(SESSION_USUARIO_ID);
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

    @PutMapping("/perfil")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(@Valid @RequestBody ActualizarPerfilRequest request,
            HttpSession session) {
        Long idUsuario = extraerUsuarioId(session);
        if (idUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UsuarioResponse actualizado = authServicio.actualizarPerfil(idUsuario, request);
        return ResponseEntity.ok(actualizado);
    }
}
