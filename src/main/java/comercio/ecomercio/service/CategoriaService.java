package comercio.ecomercio.service;

import comercio.ecomercio.dto.CategoriaRequest;
import comercio.ecomercio.dto.CategoriaResponse;
import comercio.ecomercio.entity.Categoria;
import comercio.ecomercio.exception.Excepciones;
import comercio.ecomercio.repository.CategoriaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepositorio;

    public CategoriaService(CategoriaRepository categoriaRepositorio) {
        this.categoriaRepositorio = categoriaRepositorio;
    }

    public List<CategoriaResponse> listarTodas() {
        return categoriaRepositorio.findAllByOrderByNombreCategoriaAsc().stream()
                .map(c -> new CategoriaResponse(c.getIdCategoria(), c.getNombreCategoria()))
                .toList();
    }

    public Categoria obtenerEntidadPorId(Long id) {
        if (id == null) {
            return null;
        }
        return categoriaRepositorio.findById(id)
                .orElseThrow(() -> new Excepciones("Categoría no encontrada con ID: " + id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        String nombreLimpio = request.nombreCategoria().trim();
        if (categoriaRepositorio.existsByNombreCategoriaIgnoreCase(nombreLimpio)) {
            throw new Excepciones("Ya existe una categoría con el nombre: " + nombreLimpio);
        }
        Categoria nueva = new Categoria();
        nueva.setNombreCategoria(nombreLimpio);
        Categoria guardada = categoriaRepositorio.save(nueva);
        return new CategoriaResponse(guardada.getIdCategoria(), guardada.getNombreCategoria());
    }
}
