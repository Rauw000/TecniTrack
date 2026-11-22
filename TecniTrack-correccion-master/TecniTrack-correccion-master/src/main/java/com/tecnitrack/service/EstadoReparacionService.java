package com.tecnitrack.service;

import com.tecnitrack.domain.HistorialEstado;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.HistorialEstadoRepository;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.time.LocalDateTime;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstadoReparacionService {

    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialRepository;

    public EstadoReparacionService(
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            HistorialEstadoRepository historialRepository) {

        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
    }

    @Transactional
    public void cambiarEstado(
            Long idOrden,
            String correoTecnico,
            String nuevoEstado) {

        Usuario tecnico = usuarioRepository
                .findByCorreo(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "El técnico no existe."));

        if (!Boolean.TRUE.equals(tecnico.getActivo())
                || tecnico.getRol() == null
                || !("Técnico".equals(tecnico.getRol().getNombre())
                || "Tecnico".equals(tecnico.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Solo un técnico activo puede actualizar reparaciones.");
        }

        OrdenReparacion orden = ordenRepository.findById(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La orden no existe."));

        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new AccessDeniedException(
                    "No tenés permiso para modificar esta orden.");
        }

        String estadoAnterior = orden.getEstadoActual();

        boolean transicionValida
                = ("Recibido".equals(estadoAnterior)
                && "En diagnóstico".equals(nuevoEstado))
                || ("Reparación autorizada".equals(estadoAnterior)
                && "En reparación".equals(nuevoEstado))
                || ("En reparación".equals(estadoAnterior)
                && "Listo para entregar".equals(nuevoEstado));

        if (!transicionValida) {
            throw new IllegalArgumentException(
                    "No se permite cambiar de "
                    + estadoAnterior + " a " + nuevoEstado + ".");
        }

        orden.setEstadoActual(nuevoEstado);

        HistorialEstado historial = new HistorialEstado();
        historial.setOrden(orden);
        historial.setUsuario(tecnico);
        historial.setEstadoAnterior(estadoAnterior);
        historial.setEstadoNuevo(nuevoEstado);
        historial.setFechaCambio(LocalDateTime.now());

        ordenRepository.save(orden);
        historialRepository.save(historial);
    }
}
