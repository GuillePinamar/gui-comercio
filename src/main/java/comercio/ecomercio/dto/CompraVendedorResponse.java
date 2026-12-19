package comercio.ecomercio.dto;

import java.math.BigDecimal;
import java.util.List;

public record CompraVendedorResponse(
        Long idCompra,
        Long idUsuario,
        String nombreComprador,
        String apellidoComprador,
        String emailComprador,
        String direccionComprador,
        String telefonoComprador,
        String ciudadComprador,
        String codigoPostalComprador,
        String provinciaComprador,
        String fechaCreacion,
        String estado,
        String estadoEnvio,
        String metodoPago,
        Long mpPaymentId,
        BigDecimal total,
        List<ItemVendedorResponse> items,
        Long numeroOrden) {

}
