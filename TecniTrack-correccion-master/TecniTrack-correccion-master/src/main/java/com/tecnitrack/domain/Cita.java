package com.tecnitrack.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cita", indexes = @Index(name = "idx_cita_fecha", columnList = "fecha_hora"))
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCita;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Usuario cliente;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_orden")
    private OrdenReparacion orden;
    @Column(nullable = false, length = 20)
    private String tipo;
    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;
    // Un solo horario confirmado: MySQL admite múltiples NULL en UNIQUE.
    @Column(name = "horario_confirmado", unique = true)
    private LocalDateTime horarioConfirmado;
    @Column(nullable = false, length = 30)
    private String estado = "Pendiente";
    @Column(nullable = false, length = 500)
    private String motivo;
    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_responsable")
    private Usuario responsable;
    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_responsable_asistencia")
    private Usuario responsableAsistencia;

    @Column(name = "fecha_asistencia")
    private LocalDateTime fechaAsistencia;
    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    public Long getIdCita() {
        return idCita;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario v) {
        cliente = v;
    }

    public OrdenReparacion getOrden() {
        return orden;
    }

    public void setOrden(OrdenReparacion v) {
        orden = v;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String v) {
        tipo = v;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime v) {
        fechaHora = v;
    }

    public LocalDateTime getHorarioConfirmado() {
        return horarioConfirmado;
    }

    public void setHorarioConfirmado(LocalDateTime v) {
        horarioConfirmado = v;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String v) {
        estado = v;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String v) {
        motivo = v;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String v) {
        motivoRechazo = v;
    }

    public Usuario getResponsable() {
        return responsable;
    }

    public void setResponsable(Usuario v) {
        responsable = v;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(LocalDateTime v) {
        fechaResolucion = v;
    }

    public Usuario getResponsableAsistencia() {
        return responsableAsistencia;
    }

    public void setResponsableAsistencia(Usuario responsableAsistencia) {
        this.responsableAsistencia = responsableAsistencia;
    }

    public LocalDateTime getFechaAsistencia() {
        return fechaAsistencia;
    }

    public void setFechaAsistencia(LocalDateTime fechaAsistencia) {
        this.fechaAsistencia = fechaAsistencia;
    }
}
