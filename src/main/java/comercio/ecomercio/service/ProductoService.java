package comercio.ecomercio.service;

import comercio.ecomercio.dto.ProductoRequest;
import comercio.ecomercio.dto.ProductoResponse;
import comercio.ecomercio.entity.Categoria;
import comercio.ecomercio.entity.Producto;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.repository.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    public static final String PREFIJO_IMAGEN_TEMP = "/api/productos/imagen-temp/";

    public record ImagenTemporal(byte[] bytes, String contentType) {

    }

    private final ProductoRepository productoRepositorio;
    private final CategoriaService categoriaServicio;
    private final Map<String, ImagenTemporal> imagenesTemporales = new ConcurrentHashMap<>();

    public ProductoService(ProductoRepository productoRepositorio, CategoriaService categoriaServicio) {
        this.productoRepositorio = productoRepositorio;
        this.categoriaServicio = categoriaServicio;
    }

    public String guardarImagenTemporal(String token, byte[] bytes, String contentType) {
        imagenesTemporales.put(token, new ImagenTemporal(bytes, contentType));
        return PREFIJO_IMAGEN_TEMP + token;
    }

    @Transactional(readOnly = true)
    public ImagenTemporal obtenerImagenPersistida(Long id) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        if (producto.getImagenBytes() == null || producto.getImagenBytes().length == 0) {
            return null;
        }
        return new ImagenTemporal(producto.getImagenBytes(), producto.getImagenContentType());
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(String nombre, Long categoriaId, BigDecimal precioMin, BigDecimal precioMax) {
        String filtroNombre = (nombre != null && !nombre.isBlank()) ? nombre.trim() : null;
        return productoRepositorio.filtrarProductos(filtroNombre, categoriaId, precioMin, precioMax).stream()
                .map(this::mapearAResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerPorId(Long id) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        return mapearAResponse(producto);
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Categoria categoria = categoriaServicio.obtenerEntidadPorId(request.idCategoria());
        Producto producto = new Producto();
        aplicarDatos(producto, request, categoria, false);
        Producto guardado = productoRepositorio.save(producto);
        sincronizarUrlImagenPersistida(guardado);
        return mapearAResponse(guardado);
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        Categoria categoria = categoriaServicio.obtenerEntidadPorId(request.idCategoria());
        aplicarDatos(producto, request, categoria, true);
        Producto actualizado = productoRepositorio.save(producto);
        sincronizarUrlImagenPersistida(actualizado);
        return mapearAResponse(actualizado);
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        productoRepositorio.delete(producto);
    }

    private void aplicarDatos(Producto producto, ProductoRequest request, Categoria categoria, boolean esActualizacion) {
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion().trim());
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        producto.setCategoria(categoria);

        String img = (request.imagenUrl() != null && !request.imagenUrl().isBlank())
                ? request.imagenUrl().trim()
                : null;

        if (img != null && img.startsWith(PREFIJO_IMAGEN_TEMP)) {
            String token = img.substring(PREFIJO_IMAGEN_TEMP.length());
            ImagenTemporal temporal = imagenesTemporales.remove(token);
            if (temporal == null) {
                throw new Excepciones("La imagen temporal expiró o no es válida. Volvé a seleccionarla.");
            }
            producto.setImagenBytes(temporal.bytes());
            producto.setImagenContentType(temporal.contentType());
            producto.setImagenUrl(img);
        } else if (img != null) {
            producto.setImagenUrl(img);
        } else if (!esActualizacion) {
            producto.setImagenUrl(null);
            producto.setImagenBytes(null);
            producto.setImagenContentType(null);
        }
    }

    private void sincronizarUrlImagenPersistida(Producto producto) {
        if (producto.getImagenBytes() != null && producto.getImagenBytes().length > 0 && producto.getIdProducto() != null) {
            String urlFinal = "/api/productos/" + producto.getIdProducto() + "/imagen";
            if (!urlFinal.equals(producto.getImagenUrl())) {
                producto.setImagenUrl(urlFinal);
                productoRepositorio.save(producto);
            }
        }
    }

    private ProductoResponse mapearAResponse(Producto p) {
        Long idCat = p.getCategoria() != null ? p.getCategoria().getIdCategoria() : null;
        String nomCat = p.getCategoria() != null ? p.getCategoria().getNombreCategoria() : null;
        String url = (p.getImagenBytes() != null && p.getImagenBytes().length > 0 && p.getIdProducto() != null)
                ? "/api/productos/" + p.getIdProducto() + "/imagen"
                : p.getImagenUrl();
        return new ProductoResponse(
                p.getIdProducto(),
                p.getNombre(),
                p.getDescripcion(),
                p.getPrecio(),
                p.getStock(),
                url,
                idCat,
                nomCat
        );
    }
}
