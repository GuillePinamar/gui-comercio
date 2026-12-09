
package comercio.ecomercio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActualizarPerfilRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
        String nombre,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 120, message = "El apellido no puede superar los 120 caracteres")
        String apellido,
        
        String avatar,

        String passwordActual,

        @Size(min = 6, max = 255, message = "La nueva contraseña debe tener al menos 6 caracteres")
        String nuevaPassword,
        
        @Size(max = 180, message = "La dirección no puede superar los 180 caracteres")
        String direccion,

        @Size(max = 100, message = "La ciudad no puede superar los 100 caracteres")
        String ciudad,

        @Size(max = 100, message = "La provincia no puede superar los 100 caracteres")
        String provincia,

        @Size(max = 20, message = "El código postal no puede superar los 20 caracteres")
        String codigoPostal,

        @Size(max = 40, message = "El teléfono no puede superar los 40 caracteres")
        String telefono
) { }
