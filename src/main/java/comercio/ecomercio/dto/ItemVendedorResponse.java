package comercio.ecomercio.dto;

import java.math.BigDecimal;

public record ItemVendedorResponse(
        Long idProducto,
        String nombreProducto,
        String imagenUrl,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal) {

}
