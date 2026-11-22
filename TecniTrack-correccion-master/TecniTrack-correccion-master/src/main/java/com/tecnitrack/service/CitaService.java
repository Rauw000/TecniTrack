package com.tecnitrack.service;

import com.tecnitrack.domain.Cita;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.CitaRepository;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitaService {

    private final CitaRepository citas;
    private final UsuarioRepository usuarios;
    private final OrdenReparacionRepository ordenes;

    public CitaService(CitaRepository citas, UsuarioRepository usuarios,
            OrdenReparacionRepository ordenes) {
        this.citas = citas;
        this.usuarios = usuarios;
        this.ordenes = ordenes;
    }

    private Usuario usuario(String correo) {
        return usuarios.findByCorreo(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }

    private boolean rol(Usuario u, String esperado) {
        return Boolean.TRUE.equals(u.getActivo()) && u.getRol() != null
                && esperado.equals(u.getRol().getNombre().replace("Técnico", "Tecnico"));
    }

    @Transactional
    public void solicitar(String correo, String tipo, Long idOrden,
            LocalDateTime fecha, String motivo) {
        Usuario cliente = usuario(correo);
        if (!rol(cliente, "Cliente")) {
            throw new IllegalArgumentException("Solo clientes activos pueden solicitar citas.");
        }
        if (!"Entrega".equals(tipo) && !"Retiro".equals(tipo)) {
            throw new IllegalArgumentException("Tipo de cita inválido.");
        }
        if (fecha == null || !fecha.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Seleccioná una fecha futura.");
        }
        if (fecha.getMinute() % 30 != 0 || fecha.getSecond() != 0 || fecha.getNano() != 0) {
            throw new IllegalArgumentException("Seleccioná una hora en intervalos de 30 minutos.");
        }
        if (motivo == null || motivo.isBlank() || motivo.trim().length() > 500) {
            throw new IllegalArgumentException("Ingresá un motivo de hasta 500 caracteres.");
        }
        OrdenReparacion orden = null;
        if (idOrden != null) {
            orden = ordenes.findById(idOrden)
                    .orElseThrow(() -> new IllegalArgumentException("La orden no existe."));
            if (!orden.getEquipo().getCliente().getIdUsuario().equals(cliente.getIdUsuario())) {
                throw new IllegalArgumentException("La orden no te pertenece.");
            }
        }
        if ("Retiro".equals(tipo)) {
            if (orden == null) {
                throw new IllegalArgumentException("Para retirar un equipo debés seleccionar una orden.");
            }
            if (!List.of("Listo para entregar", "Pendiente de devolución").contains(orden.getEstadoActual())) {
                throw new IllegalArgumentException("El equipo todavía no está listo para retiro.");
            }
        }
        Cita cita = new Cita();
        cita.setCliente(cliente);
        cita.setOrden(orden);
        cita.setTipo(tipo);
        cita.setFechaHora(fecha);
        cita.setMotivo(motivo.trim());
        citas.save(cita);
    }

    @Transactional(readOnly = true)
    public List<Cita> misCitas(String correo) {
        Usuario cliente = usuario(correo);
        if (!rol(cliente, "Cliente")) {
            throw new IllegalArgumentException("Acceso denegado.");
        }
        return citas.findByCliente_IdUsuarioOrderByFechaHoraDesc(cliente.getIdUsuario());
    }

    @Transactional(readOnly = true)
    public List<Cita> todas(String correo) {
        Usuario u = usuario(correo);
        if (!rol(u, "Administrador") && !rol(u, "Tecnico")) {
            throw new IllegalArgumentException("Acceso denegado.");
        }
        return citas.findAllByOrderByFechaHoraAsc();
    }

    @Transactional
    public void cancelar(Long id, String correo) {
        Usuario cliente = usuario(correo);
        Cita c = citas.buscarParaDecision(id)
                .orElseThrow(() -> new IllegalArgumentException("La cita no existe."));
        if (!rol(cliente, "Cliente") || !c.getCliente().getIdUsuario().equals(cliente.getIdUsuario())) {
            throw new IllegalArgumentException("No podés cancelar esta cita.");
        }
        if (!"Pendiente".equals(c.getEstado())) {
            throw new IllegalArgumentException("Solo se pueden cancelar citas pendientes.");
        }
        c.setEstado("Cancelada");
        c.setFechaResolucion(LocalDateTime.now());
    }

    @Transactional
    public void decidir(Long id, String correo, boolean aprobar, String motivoRechazo) {
        Usuario responsable = usuario(correo);
        if (!rol(responsable, "Administrador") && !rol(responsable, "Tecnico")) {
            throw new IllegalArgumentException("Solo técnicos o administradores pueden decidir.");
        }
        Cita c = citas.buscarParaDecision(id)
                .orElseThrow(() -> new IllegalArgumentException("La cita no existe."));
        if (!"Pendiente".equals(c.getEstado())) {
            throw new IllegalArgumentException("Esta cita ya fue procesada.");
        }
        if (!c.getFechaHora().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("No se puede confirmar una cita pasada.");
        }
        if (aprobar) {
            if (citas.existsByHorarioConfirmado(c.getFechaHora())) {
                throw new IllegalArgumentException("El horario ya está reservado.");
            }
            c.setHorarioConfirmado(c.getFechaHora());
            c.setEstado("Confirmada");
        } else {
            if (motivoRechazo == null || motivoRechazo.isBlank() || motivoRechazo.trim().length() > 500) {
                throw new IllegalArgumentException("Indicá un motivo de rechazo (máximo 500 caracteres).");
            }
            c.setMotivoRechazo(motivoRechazo.trim());
            c.setEstado("Rechazada");
        }
        c.setResponsable(responsable);
        c.setFechaResolucion(LocalDateTime.now());
        // La restricción UNIQUE de horario_confirmado evita reservas simultáneas.
        try {
            citas.saveAndFlush(c);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("El horario ya fue reservado por otra persona.");
        }
    }
}
