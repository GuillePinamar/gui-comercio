package comercio.ecomercio.repository;

import comercio.ecomercio.entity.Compra;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CompraRepository extends JpaRepository<Compra, Long> {

    @Query("""
            SELECT DISTINCT c FROM Compra c
            LEFT JOIN FETCH c.items d
            LEFT JOIN FETCH d.producto
            WHERE c.usuario.idUsuario = :idUsuario
            ORDER BY c.fechaCreacion DESC
            """)
    List<Compra> buscarHistorialPorUsuario(@Param("idUsuario") Long idUsuario);

    @Query("""
            SELECT DISTINCT c FROM Compra c
            JOIN FETCH c.usuario
            LEFT JOIN FETCH c.items d
            LEFT JOIN FETCH d.producto
            ORDER BY c.idCompra DESC
            """)
    List<Compra> buscarTodasParaVendedor();

    @Query("""
            SELECT DISTINCT c FROM Compra c
            JOIN FETCH c.usuario
            LEFT JOIN FETCH c.items d
            LEFT JOIN FETCH d.producto
            WHERE UPPER(c.estado) = UPPER(:estado)
            ORDER BY c.idCompra DESC
            """)

    @Query("SELECT COALESCE(MAX(c.numeroOrden), 0) FROM Compra c")
    Long buscarMaxNumeroOrden();
            
    List<Compra> buscarPorEstadoParaVendedor(@Param("estado") String estado);

    Optional<Compra> findByPreferenceId(String preferenceId);

    Optional<Compra> findByMpPaymentId(Long mpPaymentId);

    boolean existsByMpPaymentId(Long mpPaymentId);


}
