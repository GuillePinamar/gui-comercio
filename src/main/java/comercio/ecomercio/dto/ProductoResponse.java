package comercio.ecomercio.dto;

import java.math.BigDecimal;

public record ProductoResponse(
        Long idProducto,
        String nombre,
        String descripcion,
        BigDecimal precio,
        Integer stock,
        String imagenUrl,
        Long idCategoria,
        String nombreCategoria) {
}