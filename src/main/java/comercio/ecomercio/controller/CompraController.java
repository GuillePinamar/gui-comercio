package comercio.ecomercio.controller;

import comercio.ecomercio.dto.CompraResponse;
import comercio.ecomercio.dto.CompraVendedorResponse;
import comercio.ecomercio.dto.CrearCompraRequest;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.service.CompraService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/compras")
public class CompraController {

    private final CompraService compraServicio;

    public CompraController(CompraService compraServicio) {
        this.compraServicio = compraServicio;
    }

    private Long exigirUsuarioId(HttpSession session) {
        if (session == null) {
            throw new Excepciones("Debes iniciar sesión para realizar o ver compras.");
        }
        Object idObj = session.getAttribute(AuthController.SESSION_USUARIO_ID);
        if (idObj == null) {
            throw new Excepciones("Debes iniciar sesión para realizar o ver compras.");
        }
        if (idObj instanceof Long idLong) {
            return idLong;
        }
        if (idObj instanceof Number num) {
            return num.longValue();
        }
        return Long.valueOf(idObj.toString());
    }

    @PostMapping
    public ResponseEntity<CompraResponse> crearCompra(
            @Valid @RequestBody CrearCompraRequest request,
            HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        CompraResponse creada = compraServicio.crearCompra(idUsuario, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PostMapping("/{id}/reintentar-pago")
    public ResponseEntity<CompraResponse> reintentarPago(
            @PathVariable Long id,
            HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        return ResponseEntity.ok(compraServicio.reintentarPago(id, idUsuario));
    }

    @GetMapping
    public ResponseEntity<List<CompraResponse>> historial(HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        return ResponseEntity.ok(compraServicio.obtenerHistorialUsuario(idUsuario));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<CompraResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        String estado = body != null ? body.get("estado") : null;
        if (estado == null || estado.isBlank()) {
            throw new Excepciones("El campo 'estado' es obligatorio.");
        }
        return ResponseEntity.ok(compraServicio.actualizarEstado(id, idUsuario, estado));
    }

    @PatchMapping("/admin/{compraId}/pago")
    public ResponseEntity<CompraVendedorResponse> actualizarPagoAdmin(
            @PathVariable Long compraId,
            @RequestParam(name = "estado") String estado,
            HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        return ResponseEntity.ok(compraServicio.actualizarEstadoPagoAdmin(compraId, idUsuario, estado));
    }

    @GetMapping("/admin")
    public ResponseEntity<List<CompraVendedorResponse>> listarComprasVendedor(
            @RequestParam(name = "estado", required = false, defaultValue = "APROBADO") String estado,
            HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        return ResponseEntity.ok(compraServicio.obtenerComprasParaVendedor(idUsuario, estado));
    }

    @PatchMapping("/admin/{compraId}/envio")
    public ResponseEntity<CompraVendedorResponse> actualizarEnvio(
            @PathVariable Long compraId,
            @RequestParam(name = "estadoEnvio", defaultValue = "ENVIADO") String estadoEnvio,
            HttpSession session) {
        Long idUsuario = exigirUsuarioId(session);
        return ResponseEntity.ok(compraServicio.actualizarEstadoEnvio(compraId, idUsuario, estadoEnvio));
    }
}
