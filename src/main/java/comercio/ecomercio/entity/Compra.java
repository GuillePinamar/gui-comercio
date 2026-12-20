package comercio.ecomercio.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "compra")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idcompra", nullable = false)
    private Long idCompra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idusuario", nullable = false)
    @ToString.Exclude
    private Usuario usuario;

    @Column(name = "fechacreacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;
    
    @PrePersist
    protected void prePersist(){
     if(this.fechaCreacion == null){
         this.fechaCreacion = LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"));
     }   
    }
    
    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "idpreferencia", length = 120)
    private String preferenceId;

    @Column(name = "mp_payment_id", unique = true)
    private Long mpPaymentId;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private List<DetalleCompra> items = new ArrayList<>();

    @Column(name = "estado_envio", nullable = false)
    private String estadoEnvio = "PENDIENTE_ENVIO";

    @Column(name = "metodo_pago", nullable = false, length = 30)
    private String metodoPago = "MERCADO_PAGO";

    @Column(name = "numero_orden", unique = true)
    private Long numeroOrden;
    
}
