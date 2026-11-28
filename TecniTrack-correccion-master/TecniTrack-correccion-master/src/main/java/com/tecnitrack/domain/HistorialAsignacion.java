package com.tecnitrack.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "historial_asignacion")
public class HistorialAsignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idHistorialAsignacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_orden", nullable = false)
    private OrdenReparacion orden;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tecnico_anterior")
    private Usuario tecnicoAnterior;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tecnico_nuevo", nullable = false)
    private Usuario tecnicoNuevo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_administrador", nullable = true)
    private Usuario administrador;

    @Column(nullable = false)
    private LocalDateTime fechaCambio;

    @Column(name = "motivo", length = 500)
    private String motivo;

    public Long getIdHistorialAsignacion() {
        return idHistorialAsignacion;
    }

    public void setIdHistorialAsignacion(Long idHistorialAsignacion) {
        this.idHistorialAsignacion = idHistorialAsignacion;
    }

    public OrdenReparacion getOrden() {
        return orden;
    }

    public void setOrden(OrdenReparacion orden) {
        this.orden = orden;
    }

    public Usuario getTecnicoAnterior() {
        return tecnicoAnterior;
    }

    public void setTecnicoAnterior(Usuario tecnicoAnterior) {
        this.tecnicoAnterior = tecnicoAnterior;
    }

    public Usuario getTecnicoNuevo() {
        return tecnicoNuevo;
    }

    public void setTecnicoNuevo(Usuario tecnicoNuevo) {
        this.tecnicoNuevo = tecnicoNuevo;
    }

    public Usuario getAdministrador() {
        return administrador;
    }

    public void setAdministrador(Usuario administrador) {
        this.administrador = administrador;
    }

    public LocalDateTime getFechaCambio() {
        return fechaCambio;
    }

    public void setFechaCambio(LocalDateTime fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
