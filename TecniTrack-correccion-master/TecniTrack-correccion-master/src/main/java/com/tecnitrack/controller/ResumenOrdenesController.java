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

@Controller
@RequestMapping("/admin/ordenes")
public class ResumenOrdenesController {

    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;
    private final OrdenReparacionService ordenService;

    public ResumenOrdenesController(
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository,
            OrdenReparacionService ordenService) {

        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
        this.ordenService = ordenService;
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

        java.util.Map<String, Long> conteos
                = new java.util.LinkedHashMap<>();

        for (String estadoActual : estados) {
            conteos.put(
                    estadoActual,
                    ordenRepository.countByEstadoActual(estadoActual)
            );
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

        if (estado != null && conteos.containsKey(estado)) {
            model.addAttribute(
                    "ordenes",
                    ordenRepository.findByEstadoActual(estado)
            );
            model.addAttribute("estadoSeleccionado", estado);
        }

        return "admin/resumen-ordenes";
    }
    // Asignar técnico a una orden recibida

    @PostMapping("/{id}/asignar")
    public String asignarTecnico(
            @PathVariable Long id,
            @RequestParam Long idTecnico,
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
                    principal.getName()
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
