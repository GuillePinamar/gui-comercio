
package comercio.ecomercio.service;

import comercio.ecomercio.dto.ActualizarPerfilRequest;
import comercio.ecomercio.dto.LoginRequest;
import comercio.ecomercio.dto.RegistroRequest;
import comercio.ecomercio.dto.UsuarioResponse;
import comercio.ecomercio.entity.Usuario;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepositorio;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepositorio, PasswordEncoder passwordEncoder) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();
        if (usuarioRepositorio.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new Excepciones("Ya existe una cuenta registrada con ese email.");
        }

        Usuario usuario = new Usuario();
        usuario.setApellido(request.apellido().trim());
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setPassword(passwordEncoder.encode(request.password()));
        usuario.setRol("USER");

        Usuario guardado = usuarioRepositorio.save(usuario);
        return mapearAUsuarioResponse(guardado);
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(Long idUsuario, ActualizarPerfilRequest request) {
        Usuario usuario = obtenerEntidadPorId(idUsuario);

        usuario.setNombre(request.nombre().trim());
        usuario.setApellido(request.apellido().trim());

        if (request.avatar() != null) {
            usuario.setAvatar(limpiarONulo(request.avatar()));
        }
        if (request.direccion() != null) {
            usuario.setDireccion(limpiarONulo(request.direccion()));
        }
        if (request.telefono() != null) {
            usuario.setTelefono(limpiarONulo(request.telefono()));
        }
        if (request.ciudad() != null) {
            usuario.setCiudad(limpiarONulo(request.ciudad()));
        }
        if (request.codigoPostal() != null) {
            usuario.setCodigoPostal(limpiarONulo(request.codigoPostal()));
        }
        if (request.provincia() != null) {
            usuario.setProvincia(limpiarONulo(request.provincia()));
        }

        if (request.nuevaPassword() != null && !request.nuevaPassword().isBlank()) {
            if (request.passwordActual() == null || request.passwordActual().isBlank()) {
                throw new Excepciones("Debés ingresar tu contraseña actual para cambiarla.");
            }
            if (!passwordEncoder.matches(request.passwordActual(), usuario.getPassword())) {
                throw new Excepciones("La contraseña actual es incorrecta.");
            }
            usuario.setPassword(passwordEncoder.encode(request.nuevaPassword()));
        }

        Usuario actualizado = usuarioRepositorio.save(usuario);
        return mapearAUsuarioResponse(actualizado);
    }

    public UsuarioResponse login(LoginRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();
        Usuario usuario = usuarioRepositorio.findByEmailIgnoreCase(emailNormalizado)
                .orElseThrow(() -> new Excepciones("Credenciales inválidas."));

        if (!passwordEncoder.matches(request.password(), usuario.getPassword())) {
            throw new Excepciones("Credenciales inválidas.");
        }

        return mapearAUsuarioResponse(usuario);
    }

    public Usuario obtenerEntidadPorId(Long idUsuario) {
        return usuarioRepositorio.findById(idUsuario)
                .orElseThrow(() -> new Excepciones("Usuario no encontrado con ID: " + idUsuario));
    }

    public UsuarioResponse obtenerPerfilPorId(Long idUsuario) {
        Usuario u = obtenerEntidadPorId(idUsuario);
        return mapearAUsuarioResponse(u);
    }

    private String limpiarONulo(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private UsuarioResponse mapearAUsuarioResponse(Usuario u) {
        return new UsuarioResponse(
                u.getIdUsuario(),
                u.getNombre(),
                u.getApellido(),
                u.getEmail(),
                u.getRol(),
                u.getAvatar(),
                u.getDireccion(),
                u.getTelefono(),
                u.getCiudad(),
                u.getCodigoPostal(),
                u.getProvincia()
        );
    }
}