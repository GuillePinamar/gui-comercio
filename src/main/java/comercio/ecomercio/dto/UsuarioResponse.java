package comercio.ecomercio.dto;

public record UsuarioResponse(
        Long idUsuario,
        String nombre,
        String apellido,
        String email,
        String rol,
        String avatar,
        String direccion,
        String telefono,
        String ciudad,
        String codigoPostal,
        String provincia) {

}
