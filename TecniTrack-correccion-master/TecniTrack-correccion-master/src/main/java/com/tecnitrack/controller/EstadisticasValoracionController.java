package com.tecnitrack.controller;

import com.tecnitrack.service.ValoracionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.CitaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.LinkedHashMap;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@PreAuthorize("hasRole('Administrador')")
public class EstadisticasValoracionController {

    private final ValoracionService valoracionService;
    private final OrdenReparacionRepository ordenRepository;
    private final CitaRepository citaRepository;

    public EstadisticasValoracionController(
            ValoracionService valoracionService,
            OrdenReparacionRepository ordenRepository,
            CitaRepository citaRepository) {

        this.valoracionService = valoracionService;
        this.ordenRepository = ordenRepository;
        this.citaRepository = citaRepository;
    }

    @GetMapping("/admin/valoraciones")
    public String mostrarEstadisticas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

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

        // Establecer el período predeterminado
        LocalDate hoy = LocalDate.now();

        if (desde == null) {
            desde = hoy.withDayOfMonth(1);
        }

        if (hasta == null) {
            hasta = hoy;
        }

// Validar el rango de fechas
        if (desde.isAfter(hasta)) {

            model.addAttribute("errorPeriodo",
                    "La fecha inicial no puede ser posterior a la final.");

            desde = hoy.withDayOfMonth(1);
            hasta = hoy;
        }

        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);

// Estadísticas de órdenes
        Map<String, Long> estadisticasOrdenes
                = new LinkedHashMap<>();

        for (Object[] fila : ordenRepository
                .contarOrdenesPorPeriodo(inicio, fin)) {

            estadisticasOrdenes.put(
                    (String) fila[0], (Long) fila[1]);
        }

        long totalOrdenesPeriodo = estadisticasOrdenes
                .values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();

        long ordenesFinalizadas
                = estadisticasOrdenes.getOrDefault("Entregado", 0L)
                + estadisticasOrdenes.getOrDefault(
                        "Devuelto sin reparación", 0L);

        long ordenesAbiertas
                = totalOrdenesPeriodo - ordenesFinalizadas;

        model.addAttribute("estadisticasOrdenes",
                estadisticasOrdenes);

        model.addAttribute("totalOrdenesPeriodo",
                totalOrdenesPeriodo);

        model.addAttribute("ordenesFinalizadas",
                ordenesFinalizadas);

        model.addAttribute("ordenesAbiertas",
                ordenesAbiertas);

// Estadísticas de citas
        Map<String, Long> estadisticasCitas
                = new LinkedHashMap<>();

        for (Object[] fila : citaRepository
                .contarCitasPorPeriodo(inicio, fin)) {

            estadisticasCitas.put(
                    (String) fila[0], (Long) fila[1]);
        }

        long totalCitas = estadisticasCitas.values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();

        long citasAsistidas
                = estadisticasCitas.getOrDefault("Asistida", 0L);

        long citasNoAsistidas
                = estadisticasCitas.getOrDefault("No asistida", 0L);

        long citasEvaluadas
                = citasAsistidas + citasNoAsistidas;

        double tasaAsistencia = citasEvaluadas > 0
                ? citasAsistidas * 100.0 / citasEvaluadas
                : 0.0;

        model.addAttribute("estadisticasCitas",
                estadisticasCitas);

        model.addAttribute("totalCitas", totalCitas);

        model.addAttribute("citasAsistidas", citasAsistidas);

        model.addAttribute("citasNoAsistidas", citasNoAsistidas);

        model.addAttribute("citasEvaluadas", citasEvaluadas);

        model.addAttribute("tasaAsistencia", tasaAsistencia);
        
        return "admin/estadisticas-valoraciones";
    }
}
