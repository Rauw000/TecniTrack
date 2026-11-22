package com.tecnitrack.controller;

import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.service.DiagnosticoService;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.access.AccessDeniedException;
import java.util.List;
import java.util.Locale;
import com.tecnitrack.service.CotizacionService;
import com.tecnitrack.repository.CotizacionRepository;
import com.tecnitrack.repository.DetalleCotizacionRepository;
import com.tecnitrack.service.EstadoReparacionService;
import com.tecnitrack.domain.Diagnostico;
import com.tecnitrack.repository.DiagnosticoRepository;
import com.tecnitrack.service.OrdenReparacionService;

@Controller
@RequestMapping("/tecnico")
public class TecnicoController {

    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final DiagnosticoService diagnosticoService;
    private final CotizacionService cotizacionService;
    private final CotizacionRepository cotizacionRepository;
    private final DetalleCotizacionRepository detalleCotizacionRepository;
    private final EstadoReparacionService estadoReparacionService;
    private final DiagnosticoRepository diagnosticoRepository;
    private final OrdenReparacionService ordenReparacionService;

    public TecnicoController(
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            DiagnosticoService diagnosticoService,
            CotizacionService cotizacionService,
            CotizacionRepository cotizacionRepository,
            DetalleCotizacionRepository detalleCotizacionRepository,
            EstadoReparacionService estadoReparacionService,
            DiagnosticoRepository diagnosticoRepository,
            OrdenReparacionService ordenReparacionService) {

        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.diagnosticoService = diagnosticoService;
        this.cotizacionService = cotizacionService;
        this.cotizacionRepository = cotizacionRepository;
        this.detalleCotizacionRepository = detalleCotizacionRepository;
        this.estadoReparacionService = estadoReparacionService;
        this.diagnosticoRepository = diagnosticoRepository;
        this.ordenReparacionService = ordenReparacionService;
    }

    // HU13 - Consultar órdenes asignadas con búsqueda y filtros
    @GetMapping("/ordenes")
    public String consultarOrdenes(
            Principal principal,
            @RequestParam(required = false) String buscar,
            @RequestParam(required = false) String estado,
            Model model) {

        Usuario tecnico = usuarioRepository
                .findByCorreo(principal.getName())
                .orElseThrow(() -> new IllegalStateException(
                "Usuario no encontrado"));

        // Obtener solamente las órdenes del técnico autenticado
        List<OrdenReparacion> ordenes = ordenRepository
                .findByTecnico_IdUsuarioOrderByFechaSolicitudDesc(
                        tecnico.getIdUsuario());

        // Buscar por número de orden o información del equipo
        if (buscar != null && !buscar.isBlank()) {

            String texto = buscar.trim().toLowerCase(Locale.ROOT);

            ordenes = ordenes.stream()
                    .filter(orden -> {
                        String numero = orden.getNumeroOrden() == null
                                ? ""
                                : orden.getNumeroOrden().toLowerCase(Locale.ROOT);

                        String equipo = orden.getEquipo() == null
                                ? ""
                                : String.join(" ",
                                        orden.getEquipo().getTipo() == null
                                        ? "" : orden.getEquipo().getTipo(),
                                        orden.getEquipo().getMarca() == null
                                        ? "" : orden.getEquipo().getMarca(),
                                        orden.getEquipo().getModelo() == null
                                        ? "" : orden.getEquipo().getModelo()
                                ).toLowerCase(Locale.ROOT);

                        return numero.contains(texto)
                                || equipo.contains(texto);
                    })
                    .toList();
        }

        // Filtrar por estado
        if (estado != null && !estado.isBlank()) {

            ordenes = ordenes.stream()
                    .filter(orden -> estado.equals(orden.getEstadoActual()))
                    .toList();
        }

        java.util.Map<Long, Boolean> cotizacionesExistentes
                = new java.util.HashMap<>();

        for (OrdenReparacion orden : ordenes) {
            cotizacionesExistentes.put(
                    orden.getIdOrden(),
                    cotizacionRepository.existsByOrden_IdOrden(
                            orden.getIdOrden())
            );
        }

        model.addAttribute(
                "cotizacionesExistentes",
                cotizacionesExistentes
        );

        model.addAttribute("ordenes", ordenes);
        model.addAttribute("buscar", buscar == null ? "" : buscar);
        model.addAttribute("estadoSeleccionado",
                estado == null ? "" : estado);

        return "tecnico/ordenes";
    }

    // Mostrar formulario de diagnóstico
    @GetMapping("/ordenes/{id}/diagnostico")
    public String formularioDiagnostico(
            @PathVariable Long id,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        Usuario tecnico = usuarioRepository
                .findByCorreo(principal.getName())
                .orElseThrow(() -> new IllegalStateException(
                "Usuario no encontrado."));

        OrdenReparacion orden = ordenRepository.findById(id)
                .orElse(null);

        if (orden == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "La orden no existe.");
            return "redirect:/tecnico/ordenes";
        }

        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new AccessDeniedException(
                    "No tenés permiso para consultar esta orden.");
        }

        if (!"Recibido".equals(orden.getEstadoActual())) {
            redirectAttributes.addFlashAttribute(
                    "error", "Esta orden no está disponible para diagnóstico.");
            return "redirect:/tecnico/ordenes";
        }

        model.addAttribute("orden", orden);

        return "tecnico/diagnostico";
    }

    //Guardar diagnóstico
    @PostMapping("/ordenes/{id}/diagnostico")
    public String guardarDiagnostico(
            @PathVariable Long id,
            @RequestParam String descripcion,
            @RequestParam String reparacionRecomendada,
            @RequestParam BigDecimal costoEstimado,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            diagnosticoService.registrarDiagnostico(
                    id,
                    principal.getName(),
                    descripcion,
                    reparacionRecomendada,
                    costoEstimado
            );

            redirectAttributes.addFlashAttribute(
                    "exito", "Diagnóstico registrado correctamente.");

            return "redirect:/tecnico/ordenes";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());

            return "redirect:/tecnico/ordenes/" + id + "/diagnostico";
        }
    }

    // Consultar detalle de una orden asignada
    @GetMapping("/ordenes/{id}/detalle")
    public String verDetalleOrden(
            @PathVariable Long id,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Obtener al técnico que inició sesión
        Usuario tecnico = usuarioRepository
                .findByCorreo(principal.getName())
                .orElseThrow(() -> new IllegalStateException(
                "Usuario no encontrado."));

        // Buscar la orden
        OrdenReparacion orden = ordenRepository.findById(id)
                .orElse(null);

        // Comprobar que la orden exista
        if (orden == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "La orden solicitada no existe.");

            return "redirect:/tecnico/ordenes";
        }

        // Comprobar que la orden pertenezca al técnico
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new AccessDeniedException(
                    "No tenés permiso para consultar esta orden.");
        }

        // Enviar la información a la vista
        model.addAttribute("orden", orden);

        return "tecnico/detalle";
    }

    // Mostrar formulario de cotización
    @GetMapping("/ordenes/{id}/cotizacion")
    public String formularioCotizacion(
            @PathVariable Long id,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Identificar al técnico autenticado
        Usuario tecnico = usuarioRepository
                .findByCorreo(principal.getName())
                .orElseThrow(() -> new IllegalStateException(
                "Usuario no encontrado."));

        // Buscar la orden de reparación
        OrdenReparacion orden = ordenRepository.findById(id)
                .orElse(null);

        if (orden == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "La orden no existe.");

            return "redirect:/tecnico/ordenes";
        }

        // Verificar que la orden pertenezca al técnico
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new AccessDeniedException(
                    "No tenés permiso para cotizar esta orden.");
        }

        // Solo permitir cotizaciones de órdenes diagnosticadas
        if (!"En diagnóstico".equals(orden.getEstadoActual())) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La orden debe estar en diagnóstico para cotizar.");

            return "redirect:/tecnico/ordenes";
        }

        // Buscar el diagnóstico asociado a la orden
        Diagnostico diagnostico = diagnosticoRepository
                .findByOrden_IdOrden(id)
                .orElseThrow(() -> new IllegalStateException(
                "La orden no tiene un diagnóstico registrado."));

// Preparar la descripción sugerida
        String descripcionSugerida
                = "Diagnóstico:\n"
                + diagnostico.getDescripcion()
                + "\n\nReparación recomendada:\n"
                + diagnostico.getReparacionRecomendada();

// Enviar la información al formulario
        model.addAttribute("orden", orden);
        model.addAttribute("descripcionSugerida", descripcionSugerida);

        return "tecnico/cotizacion";
    }

    // Guardar cotización
    @PostMapping("/ordenes/{id}/cotizacion")
    public String guardarCotizacion(
            @PathVariable Long id,
            @RequestParam String descripcion,
            @RequestParam List<String> conceptos,
            @RequestParam List<BigDecimal> costos,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            cotizacionService.crearCotizacion(
                    id,
                    principal.getName(),
                    descripcion,
                    conceptos,
                    costos
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Cotización guardada como borrador correctamente."
            );

            return "redirect:/tecnico/ordenes";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/tecnico/ordenes/"
                    + id + "/cotizacion";
        }
    }

    //Consultar cotización de una orden
    @GetMapping("/ordenes/{id}/cotizacion/ver")
    public String verCotizacion(
            @PathVariable Long id,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Obtener al técnico autenticado
        Usuario tecnico = usuarioRepository
                .findByCorreo(principal.getName())
                .orElseThrow(() -> new IllegalStateException(
                "Usuario no encontrado."));

        // Buscar la orden
        OrdenReparacion orden = ordenRepository.findById(id)
                .orElse(null);

        if (orden == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "La orden no existe.");

            return "redirect:/tecnico/ordenes";
        }

        // Verificar que la orden pertenezca al técnico
        if (orden.getTecnico() == null
                || !orden.getTecnico().getIdUsuario()
                        .equals(tecnico.getIdUsuario())) {

            throw new AccessDeniedException(
                    "No tenés permiso para consultar esta cotización.");
        }

        // Buscar la cotización asociada
        var cotizacion = cotizacionRepository
                .findByOrden_IdOrden(id)
                .orElse(null);

        if (cotizacion == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Esta orden todavía no tiene cotización.");

            return "redirect:/tecnico/ordenes";
        }

        // Enviar los datos a la vista
        model.addAttribute("orden", orden);
        model.addAttribute("cotizacion", cotizacion);

        model.addAttribute(
                "detalles",
                detalleCotizacionRepository.findByCotizacion_IdCotizacion(
                        cotizacion.getIdCotizacion())
        );

        return "tecnico/ver-cotizacion";
    }

    // HU15 - Enviar cotización al cliente
    @PostMapping("/ordenes/{id}/cotizacion/enviar")
    public String enviarCotizacion(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            // Buscar la cotización asociada a la orden
            var cotizacion = cotizacionRepository
                    .findByOrden_IdOrden(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                    "La orden no tiene una cotización registrada."));

            // Enviar la cotización
            cotizacionService.enviarCotizacion(
                    cotizacion.getIdCotizacion(),
                    principal.getName()
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Cotización enviada correctamente. "
                    + "La orden está pendiente de aprobación."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage()
            );
        }

        return "redirect:/tecnico/ordenes/" + id + "/cotizacion/ver";
    }

    // HU16 - Cambiar estado de una reparación
    @PostMapping("/ordenes/{id}/estado")
    public String cambiarEstadoReparacion(
            @PathVariable Long id,
            @RequestParam String nuevoEstado,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            estadoReparacionService.cambiarEstado(
                    id,
                    principal.getName(),
                    nuevoEstado
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Estado de reparación actualizado correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/tecnico/ordenes/" + id + "/detalle";
    }
    // Consultar órdenes disponibles para tomar

    @GetMapping("/ordenes/disponibles")
    public String consultarOrdenesDisponibles(Model model) {

        List<OrdenReparacion> ordenesDisponibles = ordenRepository
                .findByTecnicoIsNullAndEstadoActualOrderByFechaSolicitudAsc(
                        "Recibido");

        model.addAttribute("ordenesDisponibles", ordenesDisponibles);

        return "tecnico/ordenes-disponibles";
    }

// Tomar una orden disponible
    @PostMapping("/ordenes/{id}/tomar")
    public String tomarOrden(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            ordenReparacionService.tomarOrden(id, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "exito", "La orden fue asignada correctamente a tu cuenta.");

            return "redirect:/tecnico/ordenes";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());

            return "redirect:/tecnico/ordenes/disponibles";
        }
    }

}
