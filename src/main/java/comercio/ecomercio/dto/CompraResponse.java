package comercio.ecomercio.dto;

import java.math.BigDecimal;
import java.util.List;

public record CompraResponse(
        Long idCompra,
        Long idUsuario,
        String nombreUsuario,
        String fechaCreacion,
        String estado,
        String metodoPago,
        BigDecimal total,
        String preferenceId,
        String urlPago,
        List<DetalleCompraResponse> items,
        Long numeroOrden) {

}
