package com.tecnitrack.controller;

import com.tecnitrack.service.ValoracionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("hasRole('Administrador')")
public class EstadisticasValoracionController {

    private final ValoracionService valoracionService;

    public EstadisticasValoracionController(
            ValoracionService valoracionService) {

        this.valoracionService = valoracionService;
    }

    @GetMapping("/admin/valoraciones")
    public String mostrarEstadisticas(Model model) {

        // Total de valoraciones
        model.addAttribute(
                "totalValoraciones",
                valoracionService.obtenerTotalValoraciones()
        );

        // Promedio general
        model.addAttribute(
                "promedio",
                valoracionService.obtenerPromedioCalificaciones()
        );

        // Distribución de estrellas
        model.addAttribute(
                "cincoEstrellas",
                valoracionService.contarPorCalificacion(5)
        );

        model.addAttribute(
                "cuatroEstrellas",
                valoracionService.contarPorCalificacion(4)
        );

        model.addAttribute(
                "tresEstrellas",
                valoracionService.contarPorCalificacion(3)
        );

        model.addAttribute(
                "dosEstrellas",
                valoracionService.contarPorCalificacion(2)
        );

        model.addAttribute(
                "unaEstrella",
                valoracionService.contarPorCalificacion(1)
        );

        // Últimas cinco valoraciones
        model.addAttribute(
                "valoracionesRecientes",
                valoracionService.listarValoracionesRecientes()
        );

        return "admin/estadisticas-valoraciones";
    }
}
