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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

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

        return u != null
                && Boolean.TRUE.equals(u.getActivo())
                && u.getRol() != null
                && u.getRol().getNombre() != null
                && esperado.equals(u.getRol().getNombre()
                        .replace("Técnico", "Tecnico"));
    }

    @Transactional
    public void solicitar(String correo, String tipo, Long idOrden,
            LocalDateTime fecha, String motivo) {
        Usuario cliente = usuarios
                .buscarUsuarioPorCorreoParaActualizacion(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                "Usuario no encontrado."));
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
        // Validar horario de atención
        if (!horarioLaboral(fecha)) {
            throw new IllegalArgumentException(
                    "Seleccioná un horario dentro de nuestra jornada de atención.");
        }

        // Evitar solicitar un horario confirmado
        if (citas.existsByHorarioConfirmado(fecha)) {
            throw new IllegalArgumentException(
                    "El horario seleccionado ya está reservado.");
        }
        if (motivo == null || motivo.isBlank() || motivo.trim().length() > 500) {
            throw new IllegalArgumentException("Ingresá un motivo de hasta 500 caracteres.");
        }
        OrdenReparacion orden = null;
        if (idOrden != null) {
            orden = ordenes.buscarOrdenParaAsignacion(idOrden)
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

        // Evitar solicitudes de citas duplicadas
        if (citas.existsByCliente_IdUsuarioAndFechaHoraAndEstadoIn(
                cliente.getIdUsuario(),
                fecha,
                List.of("Pendiente", "Confirmada"))) {

            throw new IllegalArgumentException(
                    "Ya tenés una cita solicitada para ese horario.");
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
        Usuario cliente = usuarios
                .buscarUsuarioPorCorreoParaActualizacion(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                "Usuario no encontrado."));
        Cita c = citas.buscarParaDecision(id)
                .orElseThrow(() -> new IllegalArgumentException("La cita no existe."));
        if (!rol(cliente, "Cliente") || !c.getCliente().getIdUsuario().equals(cliente.getIdUsuario())) {
            throw new IllegalArgumentException("No podés cancelar esta cita.");
        }
        if (!List.of("Pendiente", "Confirmada")
                .contains(c.getEstado())) {

            throw new IllegalArgumentException(
                    "Solo se pueden cancelar citas pendientes o confirmadas.");
        }

        if (!c.getFechaHora().isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "No se puede cancelar una cita pasada.");
        }

        // Liberar el horario reservado
        c.setHorarioConfirmado(null);

        // Registrar la cancelación
        c.setEstado("Cancelada");
        c.setFechaResolucion(LocalDateTime.now());
    }

    @Transactional
    public void decidir(Long id, String correo, boolean aprobar, String motivoRechazo) {
        Usuario responsable = usuarios
                .buscarUsuarioPorCorreoParaActualizacion(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                "Usuario no encontrado."));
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

    // Verificar el horario de atención
    private boolean horarioLaboral(LocalDateTime fecha) {

        DayOfWeek dia = fecha.getDayOfWeek();
        LocalTime hora = fecha.toLocalTime();

        if (dia == DayOfWeek.SATURDAY
                || dia == DayOfWeek.SUNDAY) {
            return false;
        }

        boolean manana = !hora.isBefore(LocalTime.of(8, 0))
                && hora.isBefore(LocalTime.of(12, 0));

        boolean tarde = !hora.isBefore(LocalTime.of(13, 0))
                && hora.isBefore(LocalTime.of(17, 0));

        return manana || tarde;
    }

// Consultar los horarios disponibles
    @Transactional(readOnly = true)
    public List<String> horariosDisponibles(
            String correo, LocalDate fecha) {

        Usuario cliente = usuario(correo);

        if (!rol(cliente, "Cliente")) {
            throw new IllegalArgumentException("Acceso denegado.");
        }

        List<String> disponibles = new ArrayList<>();

        if (fecha == null || fecha.isBefore(LocalDate.now())
                || fecha.getDayOfWeek() == DayOfWeek.SATURDAY
                || fecha.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return disponibles;
        }

        Set<LocalDateTime> ocupados = new HashSet<>(
                citas.buscarHorariosOcupados(
                        fecha.atStartOfDay(),
                        fecha.plusDays(1).atStartOfDay(),
                        cliente.getIdUsuario()));

        LocalDateTime ahora = LocalDateTime.now();

        for (LocalTime hora = LocalTime.of(8, 0);
                hora.isBefore(LocalTime.of(17, 0));
                hora = hora.plusMinutes(30)) {

            LocalDateTime horario = fecha.atTime(hora);

            if (horario.isAfter(ahora)
                    && horarioLaboral(horario)
                    && !ocupados.contains(horario)) {

                disponibles.add(hora.toString());
            }
        }

        return disponibles;
    }

    @Transactional
    public void reprogramar(Long id, String correo,
            LocalDateTime nuevaFecha) {

        Usuario cliente = usuarios
                .buscarUsuarioPorCorreoParaActualizacion(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                "Usuario no encontrado."));

        Cita c = citas.buscarParaDecision(id)
                .orElseThrow(() -> new IllegalArgumentException(
                "La cita no existe."));

        // Validar propietario
        if (!rol(cliente, "Cliente")
                || !c.getCliente().getIdUsuario()
                        .equals(cliente.getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No podés reprogramar esta cita.");
        }

        // Validar estado
        if (!List.of("Pendiente", "Confirmada")
                .contains(c.getEstado())) {

            throw new IllegalArgumentException(
                    "Esta cita no puede ser reprogramada.");
        }

        // Validar fecha original
        if (!c.getFechaHora().isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "No se puede reprogramar una cita pasada.");
        }

        // Evitar seleccionar la misma fecha y hora
        if (nuevaFecha == null
                || nuevaFecha.equals(c.getFechaHora())) {

            throw new IllegalArgumentException(
                    "Seleccioná un horario diferente.");
        }

        Long idOrden = c.getOrden() != null
                ? c.getOrden().getIdOrden() : null;

        // Crear la nueva cita reutilizando las validaciones
        solicitar(correo, c.getTipo(), idOrden,
                nuevaFecha, c.getMotivo());

        // Liberar el horario anterior
        c.setHorarioConfirmado(null);
        c.setEstado("Reprogramada");
        c.setFechaResolucion(LocalDateTime.now());

        citas.save(c);
    }

    @Transactional
    public void registrarAsistencia(Long id, String correo,
            boolean asistio) {

        Usuario responsable = usuarios
                .buscarUsuarioPorCorreoParaActualizacion(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                "Usuario no encontrado."));

        // Validar permisos
        if (!rol(responsable, "Administrador")
                && !rol(responsable, "Tecnico")) {

            throw new IllegalArgumentException(
                    "No tenés permisos para registrar asistencia.");
        }

        Cita c = citas.buscarParaDecision(id)
                .orElseThrow(() -> new IllegalArgumentException(
                "La cita no existe."));

        // Validar estado
        if (!"Confirmada".equals(c.getEstado())) {

            throw new IllegalArgumentException(
                    "Solo se puede registrar asistencia de citas confirmadas.");
        }

        LocalDateTime ahora = LocalDateTime.now();

        // Impedir registrar asistencia anticipadamente
        if (ahora.isBefore(c.getFechaHora())) {

            throw new IllegalArgumentException(
                    "La cita todavía no ha comenzado.");
        }

        // Esperar a que termine la cita para marcar inasistencia
        if (!asistio
                && ahora.isBefore(c.getFechaHora().plusMinutes(30))) {

            throw new IllegalArgumentException(
                    "La cita todavía no ha finalizado.");
        }

        // Registrar asistencia
        c.setEstado(asistio ? "Asistida" : "No asistida");
        c.setResponsableAsistencia(responsable);
        c.setFechaAsistencia(ahora);

        citas.save(c);
    }
}
