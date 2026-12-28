package comercio.ecomercio.service;

import comercio.ecomercio.dto.CompraResponse;
import comercio.ecomercio.dto.CompraVendedorResponse;
import comercio.ecomercio.dto.CrearCompraRequest;
import comercio.ecomercio.dto.DetalleCompraResponse;
import comercio.ecomercio.dto.ItemCompraRequest;
import comercio.ecomercio.dto.ItemVendedorResponse;
import comercio.ecomercio.entity.Compra;
import comercio.ecomercio.entity.DetalleCompra;
import comercio.ecomercio.entity.Producto;
import comercio.ecomercio.entity.Usuario;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.repository.CompraRepository;
import comercio.ecomercio.repository.ProductoRepository;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompraService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger log = LoggerFactory.getLogger(CompraService.class);

    private final CompraRepository compraRepositorio;
    private final ProductoRepository productoRepositorio;
    private final AuthService authServicio;
    private final MercadoPagoService mercadoPagoServicio;

    public CompraService(
            CompraRepository compraRepositorio,
            ProductoRepository productoRepositorio,
            AuthService authServicio,
            MercadoPagoService mercadoPagoServicio) {
        this.compraRepositorio = compraRepositorio;
        this.productoRepositorio = productoRepositorio;
        this.authServicio = authServicio;
        this.mercadoPagoServicio = mercadoPagoServicio;
    }

    @Transactional
    public CompraResponse crearCompra(Long idUsuario, CrearCompraRequest request) {
        if (idUsuario == null) {
            throw new Excepciones("Debe iniciar sesión para realizar una compra.");
        }
        Usuario usuario = authServicio.obtenerEntidadPorId(idUsuario);

        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new Excepciones("El carrito está vacío.");
        }

        String metodoPago = (request.metodoPago() == null || request.metodoPago().isBlank())
                ? "MERCADO_PAGO"
                : request.metodoPago().trim().toUpperCase();

        if (!List.of("MERCADO_PAGO", "TRANSFERENCIA").contains(metodoPago)) {
            throw new Excepciones("Método de pago no válido: " + request.metodoPago());
        }

        Compra compra = new Compra();
        compra.setUsuario(usuario);
        compra.setMetodoPago(metodoPago);
        compra.setEstado("PENDIENTE");
        compra.setEstadoEnvio("PENDIENTE_ENVIO");

        BigDecimal total = BigDecimal.ZERO;
        List<DetalleCompra> detalles = new ArrayList<>();

        for (ItemCompraRequest itemReq : request.items()) {
            Producto producto = productoRepositorio.findById(itemReq.idProducto())
                    .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + itemReq.idProducto()));

            if (itemReq.cantidad() == null || itemReq.cantidad() <= 0) {
                throw new Excepciones("La cantidad debe ser mayor a 0 para: " + producto.getNombre());
            }

            if (producto.getStock() < itemReq.cantidad()) {
                throw new Excepciones(
                        "Stock insuficiente para '" + producto.getNombre() + "'. Disponible: " + producto.getStock());
            }

            producto.setStock(producto.getStock() - itemReq.cantidad());
            productoRepositorio.save(producto);

            BigDecimal precioUnitario = producto.getPrecio();
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(itemReq.cantidad()));
            total = total.add(subtotal);

            DetalleCompra detalle = new DetalleCompra();
            detalle.setCompra(compra);
            detalle.setProducto(producto);
            detalle.setCantidad(itemReq.cantidad());
            detalle.setPrecioUnitario(precioUnitario);
            detalles.add(detalle);
        }

        compra.setItems(detalles);
        compra.setTotal(total);

        Compra guardada = compraRepositorio.save(compra);

        // Asignar número de orden correlativo sin tocar idCompra (external_reference de MP)
        Long ultimoNumero = compraRepositorio.buscarMaxNumeroOrden();
        long siguienteNumero = (ultimoNumero == null ? 0L : ultimoNumero) + 1L;
        guardada.setNumeroOrden(siguienteNumero);
        guardada = compraRepositorio.save(guardada);

        if ("TRANSFERENCIA".equals(metodoPago)) {
            return mapearAResponse(guardada, null);
        }

        MercadoPagoService.PreferenciaCreada pref = mercadoPagoServicio.crearPreferencia(guardada);
        guardada.setPreferenceId(pref.id());
        guardada = compraRepositorio.save(guardada);

        String urlPago = pref.initPoint() != null ? pref.initPoint() : pref.sandboxInitPoint();
        return mapearAResponse(guardada, urlPago);
    }

    @Transactional(readOnly = true)
    public List<CompraResponse> obtenerHistorialUsuario(Long idUsuario) {
        return compraRepositorio.buscarHistorialPorUsuario(idUsuario).stream()
                .map(c -> mapearAResponse(c, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CompraVendedorResponse> obtenerComprasParaVendedor(Long idUsuario, String estadoFiltro) {
        Usuario solicitante = authServicio.obtenerEntidadPorId(idUsuario);
        if (!"ADMIN".equalsIgnoreCase(solicitante.getRol())) {
            throw new Excepciones("Solo un administrador puede consultar las ventas para envío.");
        }

        List<Compra> compras = (estadoFiltro != null && !estadoFiltro.isBlank() && !"TODOS".equalsIgnoreCase(estadoFiltro))
                ? compraRepositorio.buscarPorEstadoParaVendedor(estadoFiltro.trim())
                : compraRepositorio.buscarTodasParaVendedor();

        return compras.stream()
                .map(c -> mapearAVendedorResponse(c))
                .toList();
    }

    @Transactional
    public CompraVendedorResponse actualizarEstadoEnvio(Long compraId, Long idUsuario, String nuevoEstadoEnvio) {
        Usuario solicitante = authServicio.obtenerEntidadPorId(idUsuario);
        if (!"ADMIN".equalsIgnoreCase(solicitante.getRol())) {
            throw new Excepciones("Solo un administrador puede actualizar el estado de envío.");
        }

        Compra compra = compraRepositorio.findById(compraId)
                .orElseThrow(() -> new Excepciones("Compra no encontrada con ID: " + compraId));

        String normalizado = nuevoEstadoEnvio == null ? "" : nuevoEstadoEnvio.trim().toUpperCase();
        if (!List.of("PENDIENTE_ENVIO", "ENVIADO").contains(normalizado)) {
            throw new Excepciones("Estado de envío no válido: " + nuevoEstadoEnvio);
        }

        compra.setEstadoEnvio(normalizado);
        Compra guardada = compraRepositorio.save(compra);
        return mapearAVendedorResponse(guardada);
    }

    @Transactional
    public CompraVendedorResponse actualizarEstadoPagoAdmin(Long compraId, Long idUsuario, String nuevoEstado) {
        Usuario solicitante = authServicio.obtenerEntidadPorId(idUsuario);
        if (!"ADMIN".equalsIgnoreCase(solicitante.getRol())) {
            throw new Excepciones("Solo un administrador puede aprobar o rechazar pagos.");
        }

        Compra compra = compraRepositorio.findById(compraId)
                .orElseThrow(() -> new Excepciones("Compra no encontrada con ID: " + compraId));

        String estadoNormalizado = nuevoEstado == null ? "" : nuevoEstado.trim().toUpperCase();
        if (!List.of("APROBADO", "RECHAZADO").contains(estadoNormalizado)) {
            throw new Excepciones("Estado no válido: " + nuevoEstado);
        }

        if (!"PENDIENTE".equalsIgnoreCase(compra.getEstado())) {
            throw new Excepciones("Solo se pueden gestionar compras en estado PENDIENTE.");
        }

        aplicarCambioEstado(compra, estadoNormalizado, null);
        return mapearAVendedorResponse(compra);
    }

    @Transactional
    public CompraResponse actualizarEstado(Long compraId, Long usuarioId, String nuevoEstado) {
        Compra compra = compraRepositorio.findById(compraId)
                .orElseThrow(() -> new Excepciones("Compra no encontrada con ID: " + compraId));

        if (!compra.getUsuario().getIdUsuario().equals(usuarioId)) {
            throw new Excepciones("No tenés permiso para modificar esta compra");
        }

        String estadoNormalizado = nuevoEstado.trim().toUpperCase();
        if (!List.of("PENDIENTE", "RECHAZADO").contains(estadoNormalizado)) {
            throw new Excepciones("Estado de compra no válido para actualización manual: " + nuevoEstado);
        }

        return aplicarCambioEstado(compra, estadoNormalizado, null);
    }

    @Transactional
    public void sincronizarEstadoDesdeMercadoPago(Long compraId, String estadoMercadoPago) {
        sincronizarEstadoDesdeMercadoPago(compraId, null, estadoMercadoPago);
    }

    @Transactional
    public void sincronizarEstadoDesdeMercadoPago(Long compraId, Long paymentId, String estadoMercadoPago) {
        if (compraId == null || estadoMercadoPago == null || estadoMercadoPago.isBlank()) {
            log.warn("Sincronización omitida -> compraId={}, estadoMp={}", compraId, estadoMercadoPago);
            return;
        }
        Compra compra = compraRepositorio.findById(compraId).orElse(null);
        if (compra == null) {
            log.warn("Compra no encontrada en BD -> compraId={}, paymentId={}", compraId, paymentId);
            return;
        }

        String estadoDestino = mapearEstadoMercadoPago(estadoMercadoPago);
        log.info("Sincronizando compraId={} -> estadoActual={}, estadoMp={}, estadoDestino={}, mpPaymentId={}",
                compraId, compra.getEstado(), estadoMercadoPago, estadoDestino, paymentId);

        aplicarCambioEstado(compra, estadoDestino, paymentId);
    }

   @Transactional
    public CompraResponse reintentarPago(Long compraId, Long idUsuario) {
        if (idUsuario == null) {
            throw new Excepciones("Debe iniciar sesión para reintentar el pago.");
        }

        Compra compra = compraRepositorio.findById(compraId)
                .orElseThrow(() -> new Excepciones("Compra no encontrada con ID: " + compraId));

        if (!compra.getUsuario().getIdUsuario().equals(idUsuario)) {
            throw new Excepciones("No tenés permiso para reintentar el pago de esta compra.");
        }

        String metodoPago = compra.getMetodoPago() != null ? compra.getMetodoPago().toUpperCase() : "MERCADO_PAGO";
        if (!"MERCADO_PAGO".equals(metodoPago)) {
            throw new Excepciones("Solo se puede reintentar el pago de compras abonadas con Mercado Pago.");
        }

        if (!"PENDIENTE".equalsIgnoreCase(compra.getEstado())) {
            throw new Excepciones("Solo se puede reintentar el pago de compras en estado PENDIENTE.");
        }

        MercadoPagoService.PreferenciaCreada pref = mercadoPagoServicio.crearPreferencia(compra);
        compra.setPreferenceId(pref.id());
        Compra actualizada = compraRepositorio.save(compra);

        String urlPago = pref.initPoint() != null ? pref.initPoint() : pref.sandboxInitPoint();
        return mapearAResponse(actualizada, urlPago);
    }

    private CompraResponse aplicarCambioEstado(Compra compra, String estadoDestino, Long paymentId) {
        String estadoActual = compra.getEstado();
        boolean yaAprobadaConOtroPago = "APROBADO".equals(estadoActual)
                && compra.getMpPaymentId() != null
                && paymentId != null
                && !paymentId.equals(compra.getMpPaymentId());

        if (yaAprobadaConOtroPago) {
            log.warn("Webhook ignorado por conflicto de paymentId en compra aprobada -> compraId={}, actual={}, entrante={}",
                    compra.getIdCompra(), compra.getMpPaymentId(), paymentId);
            return mapearAResponse(compra, null);
        }

        if (paymentId != null && !paymentId.equals(compra.getMpPaymentId())) {
            compra.setMpPaymentId(paymentId);
        }

        if (estadoDestino.equals(estadoActual)) {
            Compra guardada = compraRepositorio.save(compra);
            return mapearAResponse(guardada, null);
        }

        if ("APROBADO".equals(estadoActual) && !"APROBADO".equals(estadoDestino)) {
            Compra guardada = compraRepositorio.save(compra);
            return mapearAResponse(guardada, null);
        }

        if ("RECHAZADO".equals(estadoDestino) && "PENDIENTE".equals(estadoActual)) {
            for (DetalleCompra det : compra.getItems()) {
                Producto prod = det.getProducto();
                prod.setStock(prod.getStock() + det.getCantidad());
                productoRepositorio.save(prod);
            }
        }

        compra.setEstado(estadoDestino);
        Compra actualizada = compraRepositorio.save(compra);
        return mapearAResponse(actualizada, null);
    }	

    private String mapearEstadoMercadoPago(String estadoMp) {
        return switch (estadoMp.trim().toLowerCase()) {
            case "approved" ->
                "APROBADO";
            case "rejected", "cancelled" ->
                "RECHAZADO";
            default ->
                "PENDIENTE";
        };
    }

    private CompraResponse mapearAResponse(Compra c, String urlPago) {
        List<DetalleCompraResponse> itemsResp = c.getItems().stream()
                .map(d -> {
                    BigDecimal subtotal = d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad()));
                    return new DetalleCompraResponse(
                            d.getProducto().getIdProducto(),
                            d.getProducto().getNombre(),
                            d.getProducto().getImagenUrl(),
                            d.getCantidad(),
                            d.getPrecioUnitario(),
                            subtotal
                    );
                })
                .toList();

        String fechaFormateada = c.getFechaCreacion() != null
                ? c.getFechaCreacion().format(FORMATO_FECHA)
                : "";

        String metodoPagoResp = c.getMetodoPago() != null ? c.getMetodoPago() : "MERCADO_PAGO";

        return new CompraResponse(
                c.getIdCompra(),
                c.getUsuario().getIdUsuario(),
                c.getUsuario().getNombre(),
                fechaFormateada,
                c.getEstado(),
                metodoPagoResp,
                c.getTotal(),
                c.getPreferenceId(),
                urlPago,
                itemsResp,
                c.getNumeroOrden()
        );
    }

    private CompraVendedorResponse mapearAVendedorResponse(Compra c) {
        List<ItemVendedorResponse> itemsResp = c.getItems().stream()
                .map(d -> {
                    BigDecimal subtotal = d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad()));
                    return new ItemVendedorResponse(
                            d.getProducto().getIdProducto(),
                            d.getProducto().getNombre(),
                            d.getProducto().getImagenUrl(),
                            d.getCantidad(),
                            d.getPrecioUnitario(),
                            subtotal
                    );
                })
                .toList();

        String fechaFormateada = c.getFechaCreacion() != null
                ? c.getFechaCreacion().format(FORMATO_FECHA)
                : "";

        String metodoPagoResp = c.getMetodoPago() != null ? c.getMetodoPago() : "MERCADO_PAGO";

        Usuario comprador = c.getUsuario();

        return new CompraVendedorResponse(
                c.getIdCompra(),
                comprador.getIdUsuario(),
                comprador.getNombre(),
                comprador.getApellido(),
                comprador.getEmail(),
                comprador.getDireccion(),
                comprador.getTelefono(),
                comprador.getCiudad(),
                comprador.getCodigoPostal(),
                comprador.getProvincia(),
                fechaFormateada,
                c.getEstado(),
                c.getEstadoEnvio() != null ? c.getEstadoEnvio() : "PENDIENTE_ENVIO",
                metodoPagoResp,
                c.getMpPaymentId(),
                c.getTotal(),
                itemsResp,
                c.getNumeroOrden()
        );
    }
}
