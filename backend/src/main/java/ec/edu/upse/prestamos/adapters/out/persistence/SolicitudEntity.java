package ec.edu.upse.prestamos.adapters.out.persistence;

import ec.edu.upse.prestamos.domain.EstadoSolicitud;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Fila de la tabla solicitud. Solo existe en el shell; el núcleo usa domain.Solicitud. */
@Entity
@Table(name = "solicitud")
public class SolicitudEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unidad_id", nullable = false)
    private Long unidadId;

    @Column(nullable = false, length = 60)
    private String solicitante;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(name = "creada_en", nullable = false)
    private LocalDateTime creadaEn;

    @Column(name = "entregada_en")
    private LocalDateTime entregadaEn;

    @Column(name = "devuelta_en")
    private LocalDateTime devueltaEn;

    protected SolicitudEntity() {
        // requerido por JPA
    }

    public SolicitudEntity(Long id, Long unidadId, String solicitante, LocalDateTime inicio, LocalDateTime fin,
                           EstadoSolicitud estado, LocalDateTime creadaEn,
                           LocalDateTime entregadaEn, LocalDateTime devueltaEn) {
        this.id = id;
        this.unidadId = unidadId;
        this.solicitante = solicitante;
        this.inicio = inicio;
        this.fin = fin;
        this.estado = estado;
        this.creadaEn = creadaEn;
        this.entregadaEn = entregadaEn;
        this.devueltaEn = devueltaEn;
    }

    public Long getId() { return id; }
    public Long getUnidadId() { return unidadId; }
    public String getSolicitante() { return solicitante; }
    public LocalDateTime getInicio() { return inicio; }
    public LocalDateTime getFin() { return fin; }
    public EstadoSolicitud getEstado() { return estado; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
    public LocalDateTime getEntregadaEn() { return entregadaEn; }
    public LocalDateTime getDevueltaEn() { return devueltaEn; }
}
