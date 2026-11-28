package com.tecnitrack.service;

import com.tecnitrack.domain.HistorialEstado;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.HistorialEstadoRepository;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntregaEquipoService {

    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialRepository;

    public EntregaEquipoService(
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            HistorialEstadoRepository historialRepository) {

        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
    }

    @Transactional
    public void registrarEntrega(
            Long idOrden,
            String correoAdministrador,
            String personaRetira) {

        // Validar el nombre de quien retira el equipo
        if (personaRetira == null || personaRetira.isBlank()) {
            throw new IllegalArgumentException(
                    "Debés indicar quién retira el equipo.");
        }

        if (personaRetira.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar 150 caracteres.");
        }

        // Verificar que sea un administrador activo
        Usuario administrador = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoAdministrador)
                .orElseThrow(() -> new IllegalArgumentException(
                "No se encontró al administrador."));

        if (!Boolean.TRUE.equals(administrador.getActivo())
                || administrador.getRol() == null
                || !"Administrador".equals(
                        administrador.getRol().getNombre())) {

            throw new IllegalArgumentException(
                    "Solo un administrador activo puede entregar equipos.");
        }

        // Buscar la orden
        OrdenReparacion orden = ordenRepository
                .buscarOrdenParaAsignacion(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La orden de reparación no existe."));

        // Validar los estados permitidos para entrega o devolución
        String estadoAnterior = orden.getEstadoActual();

        if (!"Listo para entregar".equals(estadoAnterior)
                && !"Pendiente de devolución".equals(estadoAnterior)) {
            throw new IllegalArgumentException(
                    "La orden no está lista para entrega o devolución.");
        }

        // Evitar entregas duplicadas
        if (orden.getFechaEntrega() != null) {
            throw new IllegalArgumentException(
                    "Este equipo ya fue entregado.");
        }

        LocalDateTime fechaActual = LocalDateTime.now();

        String nuevoEstado = "Listo para entregar".equals(estadoAnterior)
                ? "Entregado"
                : "Devuelto sin reparación";

// Registrar entrega o devolución
        orden.setFechaEntrega(fechaActual);
        orden.setPersonaRetira(personaRetira.trim());
        orden.setAdminEntrega(administrador);
        orden.setEstadoActual(nuevoEstado);

        // Registrar historial
        HistorialEstado historial = new HistorialEstado();

        historial.setOrden(orden);
        historial.setUsuario(administrador);
        historial.setEstadoAnterior(estadoAnterior);
        historial.setEstadoNuevo(nuevoEstado);
        historial.setFechaCambio(fechaActual);

        // Guardar los cambios
        ordenRepository.save(orden);
        historialRepository.save(historial);
    }
}
