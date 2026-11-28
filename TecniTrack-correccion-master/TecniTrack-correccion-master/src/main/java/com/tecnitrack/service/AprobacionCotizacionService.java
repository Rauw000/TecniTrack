package com.tecnitrack.service;

import com.tecnitrack.domain.Cotizacion;
import com.tecnitrack.domain.HistorialEstado;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.CotizacionRepository;
import com.tecnitrack.repository.HistorialEstadoRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tecnitrack.repository.OrdenReparacionRepository;

@Service
public class AprobacionCotizacionService {

    private final CotizacionRepository cotizacionRepository;
    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialRepository;

    public AprobacionCotizacionService(
            CotizacionRepository cotizacionRepository,
            UsuarioRepository usuarioRepository,
            HistorialEstadoRepository historialRepository,
            OrdenReparacionRepository ordenRepository) {

        this.cotizacionRepository = cotizacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
        this.ordenRepository = ordenRepository;
    }

    @Transactional
    public void responderCotizacion(
            Long idOrden,
            String correoCliente,
            boolean aprobar) {

        // Bloquear al cliente
        Usuario cliente = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoCliente)
                .orElseThrow(() -> new IllegalArgumentException(
                "Cliente no encontrado."));

        // Validar que sea un cliente activo
        if (!Boolean.TRUE.equals(cliente.getActivo())
                || cliente.getRol() == null
                || !"Cliente".equals(cliente.getRol().getNombre())) {

            throw new IllegalArgumentException(
                    "Solo un cliente activo puede responder cotizaciones.");
        }


        // Bloquear la orden
        OrdenReparacion orden = ordenRepository
                .buscarOrdenParaAsignacion(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La orden no existe."));

        // Bloquear la cotización
        Cotizacion cotizacion = cotizacionRepository
                .buscarCotizacionParaActualizacion(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La cotización no existe."));


        // Verificar que la orden pertenece al cliente
        if (orden.getEquipo() == null
                || orden.getEquipo().getCliente() == null
                || !orden.getEquipo().getCliente().getIdUsuario()
                        .equals(cliente.getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No tenés permiso para responder esta cotización.");
        }

        // Evitar respuestas duplicadas
        if (!"Enviada".equals(cotizacion.getEstado())) {
            throw new IllegalArgumentException(
                    "Esta cotización ya fue respondida.");
        }

        if (!"Pendiente de aprobación".equals(
                orden.getEstadoActual())) {

            throw new IllegalArgumentException(
                    "La orden no está pendiente de aprobación.");
        }

        String estadoAnterior = orden.getEstadoActual();

        if (aprobar) {
            cotizacion.setEstado("Aprobada");
            orden.setEstadoActual("Reparación autorizada");
        } else {
            cotizacion.setEstado("Rechazada");
            orden.setEstadoActual("Pendiente de devolución");
        }

        //Regisatrar la fecha y hora de respuesta del cliente
        cotizacion.setFechaRespuesta(LocalDateTime.now());

        // Registrar el cambio de estado
        HistorialEstado historial = new HistorialEstado();
        historial.setOrden(orden);
        historial.setUsuario(cliente);
        historial.setEstadoAnterior(estadoAnterior);
        historial.setEstadoNuevo(orden.getEstadoActual());
        historial.setFechaCambio(LocalDateTime.now());

        cotizacionRepository.save(cotizacion);
        historialRepository.save(historial);
    }
}
