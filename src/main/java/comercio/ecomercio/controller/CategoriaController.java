package comercio.ecomercio.controller;

import comercio.ecomercio.config.AutorizacionHelper;
import comercio.ecomercio.dto.CategoriaRequest;
import comercio.ecomercio.dto.CategoriaResponse;
import comercio.ecomercio.service.CategoriaService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categorias")
@CrossOrigin(origins = "http://localhost:8080")
public class CategoriaController {

    private final CategoriaService categoriaServicio;
    private final AutorizacionHelper autorizacionHelper;

    public CategoriaController(CategoriaService categoriaServicio, AutorizacionHelper autorizacionHelper) {
        this.categoriaServicio = categoriaServicio;
        this.autorizacionHelper = autorizacionHelper;
    }

    @GetMapping
    public List<CategoriaResponse> listarCategorias() {
        return categoriaServicio.listarTodas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse crearCategoria(@Valid @RequestBody CategoriaRequest request, HttpSession session) {
        autorizacionHelper.exigirAdmin(session);
        return categoriaServicio.crear(request);
    }
}
