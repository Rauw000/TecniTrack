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
import com.tecnitrack.repository.DiagnosticoRepository;

@Service
public class CotizacionService {

    private final CotizacionRepository cotizacionRepository;
    private final DetalleCotizacionRepository detalleRepository;
    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialRepository;
    private final DiagnosticoRepository diagnosticoRepository;

    public CotizacionService(
            CotizacionRepository cotizacionRepository,
            DetalleCotizacionRepository detalleRepository,
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            HistorialEstadoRepository historialRepository,
            DiagnosticoRepository diagnosticoRepository) {

        this.cotizacionRepository = cotizacionRepository;
        this.detalleRepository = detalleRepository;
        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
        this.diagnosticoRepository = diagnosticoRepository;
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
                .buscarUsuarioPorCorreoParaActualizacion(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "Técnico no encontrado."));

        // Validar que sea un técnico activo
        if (!Boolean.TRUE.equals(tecnico.getActivo())
                || tecnico.getRol() == null
                || !("Técnico".equals(tecnico.getRol().getNombre())
                || "Tecnico".equals(tecnico.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Solo un técnico activo puede crear cotizaciones.");
        }

        // Buscar la orden
        OrdenReparacion orden = ordenRepository
                .buscarOrdenParaAsignacion(idOrden)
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

        // Verificar que exista un diagnóstico registrado
        if (!diagnosticoRepository.existsByOrden_IdOrden(idOrden)) {
            throw new IllegalArgumentException(
                    "Debés registrar un diagnóstico antes de crear una cotización.");
        }

        // Evitar cotizaciones duplicadas
        if (cotizacionRepository
                .buscarCotizacionParaActualizacion(idOrden)
                .isPresent()) {
            throw new IllegalArgumentException(
                    "Esta orden ya tiene una cotización.");
        }

        // Validar los datos y calcular el total
        BigDecimal total = validarDatosCotizacion(
                descripcion, conceptos, costos);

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

    //  Enviar cotización al cliente
    @Transactional
    public void enviarCotizacion(
            Long idOrden,
            String correoTecnico) {

        // Buscar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "Técnico no encontrado."));

        // Validar que sea un técnico activo
        if (!Boolean.TRUE.equals(tecnico.getActivo())
                || tecnico.getRol() == null
                || !("Técnico".equals(tecnico.getRol().getNombre())
                || "Tecnico".equals(tecnico.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Solo un técnico activo puede enviar cotizaciones.");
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

        // Verificar que exista un diagnóstico registrado
        if (!diagnosticoRepository.existsByOrden_IdOrden(orden.getIdOrden())) {
            throw new IllegalArgumentException(
                    "No se puede enviar una cotización sin diagnóstico.");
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
    // Editar una cotización en borrador

    @Transactional
    public void editarCotizacion(
            Long idOrden,
            String correoTecnico,
            String descripcion,
            List<String> conceptos,
            List<BigDecimal> costos) {

        // Buscar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "Técnico no encontrado."));

        // Validar que sea un técnico activo
        if (!Boolean.TRUE.equals(tecnico.getActivo())
                || tecnico.getRol() == null
                || !("Técnico".equals(tecnico.getRol().getNombre())
                || "Tecnico".equals(tecnico.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Solo un técnico activo puede editar cotizaciones.");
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

        // Verificar permisos
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No tenés permiso para editar esta cotización.");
        }

        // Solo permitir editar borradores
        if (!"Borrador".equals(cotizacion.getEstado())) {
            throw new IllegalArgumentException(
                    "Solo se pueden editar cotizaciones en borrador.");
        }

        // Validar el estado de la orden
        if (!"En diagnóstico".equals(orden.getEstadoActual())) {
            throw new IllegalArgumentException(
                    "La orden no está disponible para edición.");
        }

        // Verificar que exista el diagnóstico
        if (!diagnosticoRepository.existsByOrden_IdOrden(idOrden)) {
            throw new IllegalArgumentException(
                    "La orden debe tener un diagnóstico registrado.");
        }

        // Validar los nuevos datos
        BigDecimal total = validarDatosCotizacion(
                descripcion, conceptos, costos);

        // Actualizar la cotización
        cotizacion.setDescripcion(descripcion.trim());
        cotizacion.setTotal(total);

        cotizacionRepository.save(cotizacion);

        // Eliminar los conceptos anteriores
        detalleRepository.deleteByCotizacion_IdCotizacion(
                cotizacion.getIdCotizacion());

        // Guardar los conceptos actualizados
        for (int i = 0; i < conceptos.size(); i++) {

            DetalleCotizacion detalle = new DetalleCotizacion();

            detalle.setCotizacion(cotizacion);
            detalle.setConcepto(conceptos.get(i).trim());
            detalle.setCosto(costos.get(i));

            detalleRepository.save(detalle);
        }
    }

// Eliminar una cotización en borrador
    @Transactional
    public void eliminarCotizacion(
            Long idOrden,
            String correoTecnico) {

        // Buscar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "Técnico no encontrado."));

        // Validar que sea un técnico activo
        if (!Boolean.TRUE.equals(tecnico.getActivo())
                || tecnico.getRol() == null
                || !("Técnico".equals(tecnico.getRol().getNombre())
                || "Tecnico".equals(tecnico.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Solo un técnico activo puede eliminar cotizaciones.");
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

        // Verificar permisos
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No tenés permiso para eliminar esta cotización.");
        }

        // Solo permitir eliminar borradores
        if (!"Borrador".equals(cotizacion.getEstado())) {
            throw new IllegalArgumentException(
                    "Solo se pueden eliminar cotizaciones en borrador.");
        }

        // Validar el estado de la orden
        if (!"En diagnóstico".equals(orden.getEstadoActual())) {
            throw new IllegalArgumentException(
                    "La orden no está disponible para esta operación.");
        }

        // Eliminar primero los conceptos asociados
        detalleRepository.deleteByCotizacion_IdCotizacion(
                cotizacion.getIdCotizacion());

        detalleRepository.flush();

        // Eliminar la cotización
        cotizacionRepository.delete(cotizacion);
    }

    private BigDecimal validarDatosCotizacion(
            String descripcion,
            List<String> conceptos,
            List<BigDecimal> costos) {

        if (descripcion == null || descripcion.isBlank()
                || descripcion.trim().length() > 2000) {

            throw new IllegalArgumentException(
                    "La descripción es obligatoria y no puede superar 2000 caracteres.");
        }

        if (conceptos == null || costos == null
                || conceptos.isEmpty()
                || conceptos.size() != costos.size()) {

            throw new IllegalArgumentException(
                    "Debés agregar al menos un concepto con su costo.");
        }

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal maximo = new BigDecimal("9999999999.99");

        for (int i = 0; i < conceptos.size(); i++) {

            String concepto = conceptos.get(i);
            BigDecimal costo = costos.get(i);

            if (concepto == null || concepto.isBlank()
                    || concepto.trim().length() > 500) {

                throw new IllegalArgumentException(
                        "Cada concepto debe tener una descripción válida.");
            }

            if (costo == null
                    || costo.compareTo(BigDecimal.ZERO) < 0
                    || costo.compareTo(maximo) > 0
                    || costo.stripTrailingZeros().scale() > 2) {

                throw new IllegalArgumentException(
                        "Ingresá un costo válido con un máximo de dos decimales.");
            }

            total = total.add(costo);
        }

        if (total.compareTo(BigDecimal.ZERO) <= 0
                || total.compareTo(maximo) > 0) {

            throw new IllegalArgumentException(
                    "El total de la cotización debe ser válido y mayor que cero.");
        }

        return total;
    }

}
