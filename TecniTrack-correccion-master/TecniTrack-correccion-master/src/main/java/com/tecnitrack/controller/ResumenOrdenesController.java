package com.tecnitrack.controller;

import com.tecnitrack.repository.OrdenReparacionRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.tecnitrack.repository.UsuarioRepository;
import com.tecnitrack.domain.Usuario;
import java.util.List;
import com.tecnitrack.service.OrdenReparacionService;
import java.security.Principal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.repository.HistorialAsignacionRepository;
import com.tecnitrack.domain.HistorialAsignacion;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/ordenes")
public class ResumenOrdenesController {

    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final OrdenReparacionService ordenService;
    private final HistorialAsignacionRepository historialAsignacionRepository;

    public ResumenOrdenesController(
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            OrdenReparacionService ordenService,
            HistorialAsignacionRepository historialAsignacionRepository) {

        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.ordenService = ordenService;
        this.historialAsignacionRepository = historialAsignacionRepository;
    }

    @GetMapping("/resumen")
    public String mostrarResumen(
            @RequestParam(required = false) String estado,
            Model model) {

        String[] estados = {
            "Por recibir",
            "Recibido",
            "En diagnóstico",
            "Pendiente de aprobación",
            "Reparación autorizada",
            "En reparación",
            "Listo para entregar",
            "Pendiente de devolución"
        };

        Map<String, Long> conteos
                = new java.util.LinkedHashMap<>();

      // Inicializar todos los estados con cero órdenes
        for (String estadoActual : estados) {
            conteos.put(estadoActual, 0L);
        }

     // Obtener todos los conteos en una sola consulta
        for (Object[] fila : ordenRepository
                .contarOrdenesPorEstado(List.of(estados))) {

            conteos.put((String) fila[0], (Long) fila[1]);
        }

        model.addAttribute("conteos", conteos);

        // Obtener únicamente los técnicos activos
        List<Usuario> tecnicos = usuarioRepository.findByActivoTrue()
                .stream()
                .filter(usuario -> usuario.getRol() != null
                && ("Técnico".equals(usuario.getRol().getNombre())
                || "Tecnico".equals(usuario.getRol().getNombre())))
                .toList();

        model.addAttribute("tecnicos", tecnicos);

        // Obtener la carga de trabajo de cada técnico
        java.util.Map<Long, Long> cargaTecnicos
                = new java.util.HashMap<>();

        // Inicializar todos los técnicos con cero órdenes
        for (Usuario tecnico : tecnicos) {
            cargaTecnicos.put(tecnico.getIdUsuario(), 0L);
        }

        // Obtener las cantidades de órdenes abiertas
        for (Object[] fila : ordenRepository
                .contarOrdenesAbiertasPorTecnico(
                        List.copyOf(conteos.keySet()))) {

            cargaTecnicos.put((Long) fila[0], (Long) fila[1]);
        }

        model.addAttribute("cargaTecnicos", cargaTecnicos);

        if (estado != null && conteos.containsKey(estado)) {

            List<OrdenReparacion> ordenes
                    = ordenRepository.findByEstadoActual(estado);

            model.addAttribute("ordenes", ordenes);
            model.addAttribute("estadoSeleccionado", estado);

            List<Long> idsOrdenes = ordenes.stream()
                    .map(OrdenReparacion::getIdOrden)
                    .toList();

            Map<Long, List<HistorialAsignacion>> historiales
                    = new java.util.HashMap<>();

            if (!idsOrdenes.isEmpty()) {

                historiales = historialAsignacionRepository
                        .buscarHistorialPorOrdenes(idsOrdenes)
                        .stream()
                        .collect(Collectors.groupingBy(
                                h -> h.getOrden().getIdOrden()));
            }

            model.addAttribute("historiales", historiales);
        }

        return "admin/resumen-ordenes";
    }
    // Asignar técnico a una orden recibida

    @PostMapping("/{id}/asignar")
    public String asignarTecnico(
            @PathVariable Long id,
            @RequestParam Long idTecnico,
            @RequestParam(required = false) String motivo,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        String estado = "Recibido";

        try {
            OrdenReparacion orden = ordenRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                    "La orden de reparación no existe."));

            estado = orden.getEstadoActual();

            boolean reasignacion = orden.getTecnico() != null;

            ordenService.asignarTecnico(
                    id,
                    idTecnico,
                    principal.getName(),
                    motivo
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    reasignacion
                            ? "El técnico fue reasignado correctamente."
                            : "El técnico fue asignado correctamente.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage());
        }

        redirectAttributes.addAttribute("estado", estado);
        return "redirect:/admin/ordenes/resumen";
    }

}
