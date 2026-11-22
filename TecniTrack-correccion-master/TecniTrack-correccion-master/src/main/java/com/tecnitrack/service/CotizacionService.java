package com.tecnitrack.service;

import com.tecnitrack.domain.Cotizacion;
import com.tecnitrack.domain.DetalleCotizacion;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.CotizacionRepository;
import com.tecnitrack.repository.DetalleCotizacionRepository;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tecnitrack.domain.HistorialEstado;
import com.tecnitrack.repository.HistorialEstadoRepository;

@Service
public class CotizacionService {

    private final CotizacionRepository cotizacionRepository;
    private final DetalleCotizacionRepository detalleRepository;
    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialRepository;

    public CotizacionService(
            CotizacionRepository cotizacionRepository,
            DetalleCotizacionRepository detalleRepository,
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            HistorialEstadoRepository historialRepository) {

        this.cotizacionRepository = cotizacionRepository;
        this.detalleRepository = detalleRepository;
        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
    }

    @Transactional
    public Cotizacion crearCotizacion(
            Long idOrden,
            String correoTecnico,
            String descripcion,
            List<String> conceptos,
            List<BigDecimal> costos) {

        // Buscar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .findByCorreo(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "Técnico no encontrado."));

        // Buscar la orden
        OrdenReparacion orden = ordenRepository.findById(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La orden no existe."));

        // Validar que la orden pertenezca al técnico
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No tenés permiso para cotizar esta orden.");
        }

        // Validar el estado de la orden
        if (!"En diagnóstico".equals(orden.getEstadoActual())) {
            throw new IllegalArgumentException(
                    "La orden debe estar en diagnóstico.");
        }

        // Evitar cotizaciones duplicadas
        if (cotizacionRepository.existsByOrden_IdOrden(idOrden)) {
            throw new IllegalArgumentException(
                    "Esta orden ya tiene una cotización.");
        }

        // Validar descripción
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException(
                    "Debés ingresar una descripción.");
        }

        // Validar conceptos y costos
        if (conceptos == null || costos == null
                || conceptos.isEmpty()
                || conceptos.size() != costos.size()) {

            throw new IllegalArgumentException(
                    "Debés agregar al menos un concepto con su costo.");
        }

        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < conceptos.size(); i++) {

            if (conceptos.get(i) == null
                    || conceptos.get(i).isBlank()
                    || conceptos.get(i).length() > 500) {

                throw new IllegalArgumentException(
                        "Cada concepto debe tener una descripción válida.");
            }

            if (costos.get(i) == null
                    || costos.get(i).compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Los costos no pueden ser negativos.");
            }

            total = total.add(costos.get(i));
        }

        // El total debe ser mayor que cero
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El total debe ser mayor que cero.");
        }

        // Crear la cotización
        Cotizacion cotizacion = new Cotizacion();

        cotizacion.setOrden(orden);
        cotizacion.setDescripcion(descripcion.trim());
        cotizacion.setTotal(total);
        cotizacion.setEstado("Borrador");
        cotizacion.setFechaCreacion(LocalDateTime.now());

        cotizacion = cotizacionRepository.save(cotizacion);

        // Guardar los conceptos
        for (int i = 0; i < conceptos.size(); i++) {

            DetalleCotizacion detalle = new DetalleCotizacion();

            detalle.setCotizacion(cotizacion);
            detalle.setConcepto(conceptos.get(i).trim());
            detalle.setCosto(costos.get(i));

            detalleRepository.save(detalle);
        }

        return cotizacion;
    }

    // HU15 - Enviar cotización al cliente
    @Transactional
    public void enviarCotizacion(
            Long idCotizacion,
            String correoTecnico) {

        // Buscar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .findByCorreo(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "Técnico no encontrado."));

        // Buscar la cotización
        Cotizacion cotizacion = cotizacionRepository
                .findById(idCotizacion)
                .orElseThrow(() -> new IllegalArgumentException(
                "La cotización no existe."));

        OrdenReparacion orden = cotizacion.getOrden();

        // Verificar que la orden esté asignada al técnico
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No tenés permiso para enviar esta cotización.");
        }

        // Solo se pueden enviar borradores
        if (!"Borrador".equals(cotizacion.getEstado())) {
            throw new IllegalArgumentException(
                    "La cotización ya fue enviada.");
        }

        // Comprobar el estado de la orden
        if (!"En diagnóstico".equals(orden.getEstadoActual())) {
            throw new IllegalArgumentException(
                    "La orden no está disponible para cotización.");
        }

        // Validar el total
        if (cotizacion.getTotal() == null
                || cotizacion.getTotal()
                        .compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El total de la cotización debe ser mayor que cero.");
        }

        // Guardar el estado anterior
        String estadoAnterior = orden.getEstadoActual();

        // Actualizar cotización
        cotizacion.setEstado("Enviada");
        cotizacion.setFechaEnvio(LocalDateTime.now());

        // Actualizar orden
        orden.setEstadoActual("Pendiente de aprobación");

        // Registrar cambio en el historial
        HistorialEstado historial = new HistorialEstado();

        historial.setOrden(orden);
        historial.setUsuario(tecnico);
        historial.setEstadoAnterior(estadoAnterior);
        historial.setEstadoNuevo("Pendiente de aprobación");
        historial.setFechaCambio(LocalDateTime.now());

        // Guardar cambios
        cotizacionRepository.save(cotizacion);
        ordenRepository.save(orden);
        historialRepository.save(historial);
    }

}
