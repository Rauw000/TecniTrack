package com.tecnitrack.controller;

import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.service.ValoracionService;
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
import com.tecnitrack.repository.ValoracionRepository;

@Controller
@RequestMapping("/cliente/valoraciones")
@PreAuthorize("hasRole('Cliente')")
public class ValoracionController {

    private final ValoracionService valoracionService;
    private final OrdenReparacionRepository ordenRepository;
    private final ValoracionRepository valoracionRepository;

    public ValoracionController(
            ValoracionService valoracionService,
            OrdenReparacionRepository ordenRepository,
            ValoracionRepository valoracionRepository) {

        this.valoracionService = valoracionService;
        this.ordenRepository = ordenRepository;
        this.valoracionRepository = valoracionRepository;
    }

    @GetMapping
    public String misValoraciones(
            Principal principal,
            Model model) {

        model.addAttribute(
                "valoraciones",
                valoracionService.listarValoracionesCliente(
                        principal.getName()));

        return "valoraciones/listado";
    }

    @GetMapping("/orden/{idOrden}")
    public String formulario(
            @PathVariable Long idOrden,
            Principal principal,
            Model model,
            RedirectAttributes ra) {

        OrdenReparacion orden = ordenRepository.findById(idOrden)
                .orElse(null);

        if (orden == null
                || orden.getEquipo() == null
                || orden.getEquipo().getCliente() == null
                || !principal.getName().equals(
                        orden.getEquipo().getCliente().getCorreo())) {

            ra.addFlashAttribute(
                    "error",
                    "No tenés permiso para valorar esta orden.");

            return "redirect:/cliente/solicitudes/mis-solicitudes";
        }

        if (valoracionRepository.existsByOrden_IdOrden(idOrden)) {

            ra.addFlashAttribute(
                    "error",
                    "Esta orden ya tiene una valoración registrada."
            );

            return "redirect:/cliente/valoraciones";
        }

        String estado = orden.getEstadoActual();

        if (!"Entregado".equals(estado)
                && !"Devuelto sin reparación".equals(estado)) {

            ra.addFlashAttribute(
                    "error",
                    "La orden todavía no está finalizada.");

            return "redirect:/cliente/solicitudes/mis-solicitudes";
        }

        model.addAttribute("orden", orden);

        return "valoraciones/formulario";
    }

    @PostMapping("/orden/{idOrden}")
    public String guardar(
            @PathVariable Long idOrden,
            @RequestParam Integer calificacion,
            @RequestParam(required = false) String comentario,
            Principal principal,
            RedirectAttributes ra) {

        try {

            valoracionService.registrarValoracion(
                    idOrden,
                    principal.getName(),
                    calificacion,
                    comentario);

            ra.addFlashAttribute(
                    "exito",
                    "¡Gracias! Tu valoración fue registrada correctamente.");

            return "redirect:/cliente/valoraciones";

        } catch (IllegalArgumentException e) {

            ra.addFlashAttribute(
                    "error",
                    e.getMessage());

            return "redirect:/cliente/solicitudes/mis-solicitudes";
        }
    }
}
