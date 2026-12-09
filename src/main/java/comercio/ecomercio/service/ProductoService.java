package comercio.ecomercio.service;

import comercio.ecomercio.dto.ProductoRequest;
import comercio.ecomercio.dto.ProductoResponse;
import comercio.ecomercio.entity.Categoria;
import comercio.ecomercio.entity.Producto;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.repository.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private final ProductoRepository productoRepositorio;
    private final CategoriaService categoriaServicio;

    public ProductoService(ProductoRepository productoRepositorio, CategoriaService categoriaServicio) {
        this.productoRepositorio = productoRepositorio;
        this.categoriaServicio = categoriaServicio;
    }

    public List<ProductoResponse> listar(String nombre, Long categoriaId, BigDecimal precioMin, BigDecimal precioMax) {
        String filtroNombre = (nombre != null && !nombre.isBlank()) ? nombre.trim() : null;
        return productoRepositorio.filtrarProductos(filtroNombre, categoriaId, precioMin, precioMax).stream()
                .map(this::mapearAResponse)
                .toList();
    }

    public ProductoResponse obtenerPorId(Long id) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        return mapearAResponse(producto);
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Categoria categoria = categoriaServicio.obtenerEntidadPorId(request.idCategoria());
        Producto producto = new Producto();
        aplicarDatos(producto, request, categoria);
        Producto guardado = productoRepositorio.save(producto);
        return mapearAResponse(guardado);
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        Categoria categoria = categoriaServicio.obtenerEntidadPorId(request.idCategoria());
        aplicarDatos(producto, request, categoria);
        Producto actualizado = productoRepositorio.save(producto);
        return mapearAResponse(actualizado);
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = productoRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Producto no encontrado con ID: " + id));
        productoRepositorio.delete(producto);
    }

    private void aplicarDatos(Producto producto, ProductoRequest request, Categoria categoria) {
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion().trim());
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        String img = request.imagenUrl();
        producto.setImagenUrl((img != null && !img.isBlank()) ? img.trim() : null);
        producto.setCategoria(categoria);
    }

    private ProductoResponse mapearAResponse(Producto p) {
        Long idCat = p.getCategoria()!= null ? p.getCategoria().getIdCategoria() : null;
        String nomCat = p.getCategoria()!= null ? p.getCategoria().getNombreCategoria() : null;
        return new ProductoResponse(
                p.getIdProducto(),
                p.getNombre(),
                p.getDescripcion(),
                p.getPrecio(),
                p.getStock(),
                p.getImagenUrl(),
                idCat,
                nomCat
        );
    }
}
