package com.tecnitrack.controller;

import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.service.EntregaEquipoService;
import java.security.Principal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
@RequestMapping("/admin/entregas")
@PreAuthorize("hasRole('Administrador')")
public class EntregaController {

    private final EntregaEquipoService entregaService;
    private final OrdenReparacionRepository ordenRepository;

    public EntregaController(
            EntregaEquipoService entregaService,
            OrdenReparacionRepository ordenRepository) {

        this.entregaService = entregaService;
        this.ordenRepository = ordenRepository;
    }

    // Mostrar equipos pendientes de entrega o devolución
    @GetMapping
    public String listarPendientes(Model model) {

        List<OrdenReparacion> ordenes = ordenRepository
                .findByEstadoActualIn(
                        List.of("Listo para entregar",
                                "Pendiente de devolución"));

        model.addAttribute("ordenes", ordenes);

        return "admin/entregas";
    }

    // Mostrar formulario de entrega
    @GetMapping("/{id}")
    public String formularioEntrega(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        OrdenReparacion orden = ordenRepository.findById(id)
                .orElse(null);

        if (orden == null
                || (!"Listo para entregar".equals(orden.getEstadoActual())
                && !"Pendiente de devolución".equals(orden.getEstadoActual()))) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La orden no existe o no está pendiente de entrega o devolución.");

            return "redirect:/admin/entregas";
        }

        model.addAttribute("orden", orden);

        return "admin/formulario-entrega";
    }

    // Registrar entrega del equipo
    @PostMapping("/{id}/guardar")
    public String guardarEntrega(
            @PathVariable Long id,
            @RequestParam String personaRetira,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            entregaService.registrarEntrega(
                    id,
                    principal.getName(),
                    personaRetira);

            redirectAttributes.addFlashAttribute(
        "exito",
        "La entrega o devolución del equipo se registró correctamente.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage());
        }

        return "redirect:/admin/entregas";
    }
}
