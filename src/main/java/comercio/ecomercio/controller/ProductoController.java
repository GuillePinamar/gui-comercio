package comercio.ecomercio.controller;

import comercio.ecomercio.config.AutorizacionHelper;
import comercio.ecomercio.dto.ProductoRequest;
import comercio.ecomercio.dto.ProductoResponse;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.service.CloudinaryService;
import comercio.ecomercio.service.ProductoService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoServicio;
    private final AutorizacionHelper autorizacionHelper;
    private final CloudinaryService cloudinaryServicio;

    public ProductoController(
            ProductoService productoServicio,
            AutorizacionHelper autorizacionHelper,
            CloudinaryService cloudinaryServicio) {
        this.productoServicio = productoServicio;
        this.autorizacionHelper = autorizacionHelper;
        this.cloudinaryServicio = cloudinaryServicio;
    }

    @GetMapping
    public List<ProductoResponse> listarProductos(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) BigDecimal precioMin,
            @RequestParam(required = false) BigDecimal precioMax) {
        return productoServicio.listar(nombre, categoriaId, precioMin, precioMax);
    }

    @GetMapping("/{id}")
    public ProductoResponse obtenerProducto(@PathVariable Long id) {
        return productoServicio.obtenerPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoResponse crearProducto(@Valid @RequestBody ProductoRequest request, HttpSession session) {
        autorizacionHelper.exigirAdmin(session);
        return productoServicio.crear(request);
    }

    @PutMapping("/{id}")
    public ProductoResponse actualizarProducto(
            @PathVariable Long id,
            @Valid @RequestBody ProductoRequest request,
            HttpSession session) {
        autorizacionHelper.exigirAdmin(session);
        return productoServicio.actualizar(id, request);
    }

    @PostMapping(value = "/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity

    > subirImagenProducto(
            @RequestParam("archivo") MultipartFile archivo,
            HttpSession session) {
        autorizacionHelper.exigirAdmin(session);

        if (archivo == null || archivo.isEmpty()) {
            throw new Excepciones("Debés seleccionar una imagen.");
        }

        String contentType = archivo.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new Excepciones("El archivo debe ser una imagen válida.");
        }

        long maxBytes = 5L * 1024 * 1024; // 5 MB
        if (archivo.getSize() > maxBytes) {
            throw new Excepciones("La imagen no puede superar los 5 MB.");
        }

        String urlPublica = cloudinaryServicio.subirImagenProducto(archivo);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("imagenUrl", urlPublica));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarProducto(@PathVariable Long id, HttpSession session) {
        autorizacionHelper.exigirAdmin(session);
        productoServicio.eliminar(id);
    }
}
