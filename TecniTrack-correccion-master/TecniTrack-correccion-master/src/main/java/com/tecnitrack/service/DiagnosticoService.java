package com.tecnitrack.service;

import com.tecnitrack.domain.Diagnostico;
import com.tecnitrack.domain.HistorialEstado;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.DiagnosticoRepository;
import com.tecnitrack.repository.HistorialEstadoRepository;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiagnosticoService {

    private final DiagnosticoRepository diagnosticoRepository;
    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialRepository;

    public DiagnosticoService(
            DiagnosticoRepository diagnosticoRepository,
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            HistorialEstadoRepository historialRepository) {

        this.diagnosticoRepository = diagnosticoRepository;
        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
    }

    // Registrar diagnóstico de una orden asignada
    @Transactional
    public Diagnostico registrarDiagnostico(
            Long idOrden,
            String correoTecnico,
            String descripcion,
            String reparacionRecomendada,
            BigDecimal costoEstimado) {

        // 1. Identificar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoTecnico)
                .orElseThrow(() -> new IllegalArgumentException(
                "No se encontró al técnico."));

        if (!Boolean.TRUE.equals(tecnico.getActivo())
                || tecnico.getRol() == null
                || !("Técnico".equals(tecnico.getRol().getNombre())
                || "Tecnico".equals(tecnico.getRol().getNombre()))) {

            throw new IllegalArgumentException(
                    "Solo un técnico activo puede registrar diagnósticos.");
        }

        // 2. Validar los datos del diagnóstico
        if (descripcion == null || descripcion.isBlank()
                || descripcion.trim().length() > 2000) {

            throw new IllegalArgumentException(
                    "La descripción es obligatoria y no puede superar 2000 caracteres.");
        }

        if (reparacionRecomendada == null
                || reparacionRecomendada.isBlank()
                || reparacionRecomendada.trim().length() > 2000) {

            throw new IllegalArgumentException(
                    "La reparación recomendada es obligatoria y no puede superar 2000 caracteres.");
        }

        if (costoEstimado == null
                || costoEstimado.compareTo(BigDecimal.ZERO) < 0
                || costoEstimado.compareTo(new BigDecimal("9999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "Ingresá un costo estimado válido.");
        }

        if (costoEstimado.scale() > 2) {
            throw new IllegalArgumentException(
                    "El costo estimado no puede tener más de dos decimales.");
        }

        // 3. Buscar la orden
        OrdenReparacion orden = ordenRepository
                .buscarOrdenParaAsignacion(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La orden no existe."));

        // 4. Verificar que la orden pertenezca al técnico
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "No tenés permiso para diagnosticar esta orden.");
        }

        // 5. Validar el estado y evitar diagnósticos duplicados
        if (!"Recibido".equals(orden.getEstadoActual())) {
            throw new IllegalArgumentException(
                    "La orden no está disponible para diagnóstico.");
        }

        if (diagnosticoRepository.existsByOrden_IdOrden(idOrden)) {
            throw new IllegalArgumentException(
                    "Esta orden ya tiene un diagnóstico registrado.");
        }

        // 6. Crear el diagnóstico
        Diagnostico diagnostico = new Diagnostico();
        diagnostico.setOrden(orden);
        diagnostico.setTecnico(tecnico);
        diagnostico.setDescripcion(descripcion.trim());
        diagnostico.setReparacionRecomendada(
                reparacionRecomendada.trim());
        diagnostico.setCostoEstimado(costoEstimado);
        diagnostico.setFechaDiagnostico(LocalDateTime.now());

        // 7. Actualizar el estado de la orden
        String estadoAnterior = orden.getEstadoActual();
        orden.setEstadoActual("En diagnóstico");

        // 8. Registrar el historial del cambio
        HistorialEstado historial = new HistorialEstado();
        historial.setOrden(orden);
        historial.setUsuario(tecnico);
        historial.setEstadoAnterior(estadoAnterior);
        historial.setEstadoNuevo("En diagnóstico");
        historial.setFechaCambio(LocalDateTime.now());

        diagnosticoRepository.save(diagnostico);
        ordenRepository.save(orden);
        historialRepository.save(historial);

        return diagnostico;
    }
}
