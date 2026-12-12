package ec.edu.upse.prestamos.adapters.out.persistence;

import ec.edu.upse.prestamos.domain.EstadoUnidad;
import jakarta.persistence.*;

/** Fila de la tabla unidad. Solo existe en el shell; el núcleo usa domain.Unidad. */
@Entity
@Table(name = "unidad")
public class UnidadEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 60)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoUnidad estado;

    protected UnidadEntity() {
        // requerido por JPA
    }

    public UnidadEntity(Long id, String codigo, String nombre, String categoria, EstadoUnidad estado) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public EstadoUnidad getEstado() { return estado; }
}
