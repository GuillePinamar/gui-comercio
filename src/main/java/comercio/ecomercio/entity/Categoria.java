
package comercio.ecomercio.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "categoria")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Categoria {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idcategoria", nullable = false)
    private Long idCategoria;
    
    @Column(name = "nombrecategoria", nullable = false, unique = true, length = 100)
    private String nombreCategoria;
}
