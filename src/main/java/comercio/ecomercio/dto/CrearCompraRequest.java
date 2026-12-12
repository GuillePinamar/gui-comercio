package comercio.ecomercio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CrearCompraRequest(
        String metodoPago,
        @NotEmpty(message = "El carrito no puede estar vacío")
        @Valid
        List<ItemCompraRequest> items) {

}
