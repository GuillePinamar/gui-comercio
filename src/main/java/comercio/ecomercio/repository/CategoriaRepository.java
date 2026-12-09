
package comercio.ecomercio.repository;

import comercio.ecomercio.entity.Categoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, Long>{
    
    boolean existsByNombreCategoriaIgnoreCase(String nombreCategoria);
    List<Categoria>findAllByOrderByNombreCategoriaAsc();
}
