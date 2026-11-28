package com.tecnitrack.controller;

import com.tecnitrack.service.EstadisticasService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@PreAuthorize("hasRole('Administrador')")
public class EstadisticasValoracionController {

    private final EstadisticasService estadisticasService;

    public EstadisticasValoracionController(
            EstadisticasService estadisticasService) {

        this.estadisticasService = estadisticasService;
    }

    @GetMapping("/admin/valoraciones")
    public String mostrarEstadisticas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        model.addAllAttributes(
                estadisticasService.obtenerEstadisticas(
                        desde, hasta));

        return "admin/estadisticas-valoraciones";
    }
}
