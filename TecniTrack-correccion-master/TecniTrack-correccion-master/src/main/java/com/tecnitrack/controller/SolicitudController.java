package com.tecnitrack.controller;

import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.service.OrdenReparacionService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import com.tecnitrack.repository.CotizacionRepository;
import com.tecnitrack.repository.DetalleCotizacionRepository;
import com.tecnitrack.service.AprobacionCotizacionService;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.tecnitrack.domain.HistorialEstado;
import com.tecnitrack.repository.HistorialEstadoRepository;
import java.util.List;
import com.tecnitrack.repository.DiagnosticoRepository;
import com.tecnitrack.repository.ValoracionRepository;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/cliente/solicitudes")
public class SolicitudController {

    private final OrdenReparacionService ordenService;
    private final CotizacionRepository cotizacionRepository;
    private final DetalleCotizacionRepository detalleCotizacionRepository;
    private final AprobacionCotizacionService aprobacionCotizacionService;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final DiagnosticoRepository diagnosticoRepository;
    private final ValoracionRepository valoracionRepository;

    public SolicitudController(
            OrdenReparacionService ordenService,
            CotizacionRepository cotizacionRepository,
            DetalleCotizacionRepository detalleCotizacionRepository,
            AprobacionCotizacionService aprobacionCotizacionService,
            HistorialEstadoRepository historialEstadoRepository,
            DiagnosticoRepository diagnosticoRepository,
            ValoracionRepository valoracionRepository) {

        this.ordenService = ordenService;
        this.cotizacionRepository = cotizacionRepository;
        this.detalleCotizacionRepository = detalleCotizacionRepository;
        this.aprobacionCotizacionService = aprobacionCotizacionService;
        this.historialEstadoRepository = historialEstadoRepository;
        this.diagnosticoRepository = diagnosticoRepository;
        this.valoracionRepository = valoracionRepository;
    }

    // Mostrar formulario para registrar una solicitud
    @GetMapping("/nueva")
    public String nuevaSolicitud() {
        return "cliente/nueva-solicitud";
    }

    // Guardar solicitud de reparación
    @PostMapping("/guardar")
    public String guardarSolicitud(
            @RequestParam(defaultValue = "") String tipo,
            @RequestParam(defaultValue = "") String marca,
            @RequestParam(defaultValue = "") String modelo,
            @RequestParam(defaultValue = "") String numeroSerie,
            @RequestParam(defaultValue = "") String fallaReportada,
            Principal principal,
            Model model) {

        try {
            OrdenReparacion orden = ordenService.registrarSolicitud(
                    principal.getName(),
                    tipo,
                    marca,
                    modelo,
                    numeroSerie,
                    fallaReportada
            );

            model.addAttribute("numeroOrden",
                    orden.getNumeroOrden());

            return "cliente/solicitud-exitosa";

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            // Conservar los datos si ocurre un error
            model.addAttribute("tipo", tipo);
            model.addAttribute("marca", marca);
            model.addAttribute("modelo", modelo);
            model.addAttribute("numeroSerie", numeroSerie);
            model.addAttribute("fallaReportada", fallaReportada);

            return "cliente/nueva-solicitud";
        }
    }

    @GetMapping("/mis-solicitudes")
    public String misSolicitudes(
            Principal principal,
            Model model) {

        List<OrdenReparacion> solicitudes = ordenService.listarSolicitudesCliente(
                principal.getName());

        Set<Long> ordenesValoradas = solicitudes.stream()
                .map(OrdenReparacion::getIdOrden)
                .filter(valoracionRepository::existsByOrden_IdOrden)
                .collect(Collectors.toSet());

        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("ordenesValoradas", ordenesValoradas);

        return "cliente/mis-solicitudes";
    }

    @GetMapping("/detalle/{id}")
    public String detalleSolicitud(
            @PathVariable Long id,
            Principal principal,
            Model model) {

        try {
            OrdenReparacion orden
                    = ordenService.obtenerDetalleCliente(
                            id, principal.getName());

            model.addAttribute("orden", orden);
            var diagnostico = diagnosticoRepository
                    .findByOrden_IdOrden(id)
                    .orElse(null);

            model.addAttribute("diagnostico", diagnostico);

// Consultar cotización disponible
            var cotizacion = cotizacionRepository
                    .findByOrden_IdOrden(id)
                    .orElse(null);

            boolean cotizacionDisponible
                    = cotizacion != null
                    && !"Borrador".equals(cotizacion.getEstado());

            model.addAttribute("cotizacionDisponible", cotizacionDisponible);

// Consultar el historial de estados de la orden
            List<HistorialEstado> historial
                    = historialEstadoRepository
                            .findByOrden_IdOrdenOrderByFechaCambioDesc(id);

// Enviar el historial a la vista del cliente
            model.addAttribute("historial", historial);

            return "cliente/detalle-solicitud";

        } catch (IllegalArgumentException e) {

            return "redirect:/cliente/solicitudes/mis-solicitudes";
        }
    }

    // Consultar cotización del cliente
    @GetMapping("/detalle/{id}/cotizacion")
    public String verCotizacionCliente(
            @PathVariable Long id,
            Principal principal,
            Model model) {

        // Verificar que la solicitud pertenece al cliente
        OrdenReparacion orden;

        try {
            orden = ordenService.obtenerDetalleCliente(
                    id, principal.getName());

        } catch (IllegalArgumentException e) {
            return "redirect:/cliente/solicitudes/mis-solicitudes";
        }

        // Buscar la cotización de la orden
        var cotizacion = cotizacionRepository
                .findByOrden_IdOrden(id)
                .orElse(null);

        if (cotizacion == null
                || "Borrador".equals(cotizacion.getEstado())) {
            return "redirect:/cliente/solicitudes/detalle/" + id;
        }

        // Enviar los datos a la vista
        model.addAttribute("orden", orden);
        model.addAttribute("cotizacion", cotizacion);

        model.addAttribute(
                "detalles",
                detalleCotizacionRepository.findByCotizacion_IdCotizacion(
                        cotizacion.getIdCotizacion())
        );

        return "cliente/ver-cotizacion";
    }

    // HU10 - Aprobar cotización
    @PostMapping("/detalle/{id}/cotizacion/aprobar")
    public String aprobarCotizacion(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            // Verificar que la solicitud pertenece al cliente
            ordenService.obtenerDetalleCliente(
                    id, principal.getName());

            var cotizacion = cotizacionRepository
                    .findByOrden_IdOrden(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                    "La cotización no existe."));

            aprobacionCotizacionService.responderCotizacion(
                    cotizacion.getIdCotizacion(),
                    principal.getName(),
                    true
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Cotización aprobada correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage()
            );
        }

        return "redirect:/cliente/solicitudes/detalle/"
                + id + "/cotizacion";
    }

    // HU10 - Rechazar cotización
    @PostMapping("/detalle/{id}/cotizacion/rechazar")
    public String rechazarCotizacion(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            // Verificar que la solicitud pertenece al cliente
            ordenService.obtenerDetalleCliente(
                    id, principal.getName());

            var cotizacion = cotizacionRepository
                    .findByOrden_IdOrden(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                    "La cotización no existe."));

            aprobacionCotizacionService.responderCotizacion(
                    cotizacion.getIdCotizacion(),
                    principal.getName(),
                    false
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Cotización rechazada correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage()
            );
        }

        return "redirect:/cliente/solicitudes/detalle/"
                + id + "/cotizacion";
    }

}
