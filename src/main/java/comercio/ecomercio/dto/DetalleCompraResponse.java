package comercio.ecomercio.dto;

import java.math.BigDecimal;

public record DetalleCompraResponse(
        Long idProducto,
        String nombreProducto,
        String imagenUrl,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal) {

}
