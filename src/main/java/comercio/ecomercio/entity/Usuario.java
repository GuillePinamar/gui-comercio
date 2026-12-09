package comercio.ecomercio.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "usuario")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idusuario", nullable = false)
    private Long idUsuario;

    @Column(name = "apellido", nullable = false, length = 120)
    private String apellido;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "email", unique = true, nullable = false, length = 160)
    private String email;

    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Column(name = "rol", nullable = false, length = 30)
    private String rol = "USER";

    @Column(name = "avatar", columnDefinition = "LONGTEXT")
    private String avatar;

    @Column(name = "direccion", length = 180)
    private String direccion;

    @Column(name = "ciudad", length = 100)
    private String ciudad;

    @Column(name = "provincia", length = 100)
    private String provincia;

    @Column(name = "codigo_postal", length = 20)
    private String codigoPostal;

    @Column(name = "telefono", length = 40)
    private String telefono;
}
