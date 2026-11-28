package com.tecnitrack.service;

import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.CitaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstadisticasService {

    private final ValoracionService valoracionService;
    private final OrdenReparacionRepository ordenRepository;
    private final CitaRepository citaRepository;

    public EstadisticasService(
            ValoracionService valoracionService,
            OrdenReparacionRepository ordenRepository,
            CitaRepository citaRepository) {

        this.valoracionService = valoracionService;
        this.ordenRepository = ordenRepository;
        this.citaRepository = citaRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerEstadisticas(
            LocalDate desde, LocalDate hasta) {

        Map<String, Object> datos = new LinkedHashMap<>();

        // Estadísticas generales de valoraciones
        datos.put("totalValoraciones",
                valoracionService.obtenerTotalValoraciones());

        datos.put("promedio",
                valoracionService.obtenerPromedioCalificaciones());

        datos.put("cincoEstrellas",
                valoracionService.contarPorCalificacion(5));

        datos.put("cuatroEstrellas",
                valoracionService.contarPorCalificacion(4));

        datos.put("tresEstrellas",
                valoracionService.contarPorCalificacion(3));

        datos.put("dosEstrellas",
                valoracionService.contarPorCalificacion(2));

        datos.put("unaEstrella",
                valoracionService.contarPorCalificacion(1));

        datos.put("valoracionesRecientes",
                valoracionService.listarValoracionesRecientes());

        // Establecer período predeterminado
        LocalDate hoy = LocalDate.now();

        if (desde == null) {
            desde = hoy.withDayOfMonth(1);
        }

        if (hasta == null) {
            hasta = hoy;
        }

        // Validar rango de fechas
        if (desde.isAfter(hasta)) {

            datos.put("errorPeriodo",
                    "La fecha inicial no puede ser posterior a la final.");

            desde = hoy.withDayOfMonth(1);
            hasta = hoy;
        }

        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        datos.put("desde", desde);
        datos.put("hasta", hasta);

        // Estadísticas de órdenes
        Map<String, Long> estadisticasOrdenes
                = agruparConteos(ordenRepository
                        .contarOrdenesPorPeriodo(inicio, fin));

        long totalOrdenesPeriodo
                = sumarConteos(estadisticasOrdenes);

        long ordenesFinalizadas
                = estadisticasOrdenes.getOrDefault("Entregado", 0L)
                + estadisticasOrdenes.getOrDefault(
                        "Devuelto sin reparación", 0L);

        long ordenesAbiertas
                = totalOrdenesPeriodo - ordenesFinalizadas;

        datos.put("estadisticasOrdenes", estadisticasOrdenes);
        datos.put("totalOrdenesPeriodo", totalOrdenesPeriodo);
        datos.put("ordenesFinalizadas", ordenesFinalizadas);
        datos.put("ordenesAbiertas", ordenesAbiertas);

        // Estadísticas de citas
        Map<String, Long> estadisticasCitas
                = agruparConteos(citaRepository
                        .contarCitasPorPeriodo(inicio, fin));

        long totalCitas = sumarConteos(estadisticasCitas);

        long citasAsistidas
                = estadisticasCitas.getOrDefault("Asistida", 0L);

        long citasNoAsistidas
                = estadisticasCitas.getOrDefault("No asistida", 0L);

        long citasEvaluadas
                = citasAsistidas + citasNoAsistidas;

        double tasaAsistencia = citasEvaluadas > 0
                ? citasAsistidas * 100.0 / citasEvaluadas
                : 0.0;

        datos.put("estadisticasCitas", estadisticasCitas);
        datos.put("totalCitas", totalCitas);
        datos.put("citasAsistidas", citasAsistidas);
        datos.put("citasNoAsistidas", citasNoAsistidas);
        datos.put("citasEvaluadas", citasEvaluadas);
        datos.put("tasaAsistencia", tasaAsistencia);

        return datos;
    }

    // Convertir resultados de consultas agrupadas
    private Map<String, Long> agruparConteos(
            List<Object[]> resultados) {

        Map<String, Long> conteos = new LinkedHashMap<>();

        for (Object[] fila : resultados) {
            conteos.put((String) fila[0], (Long) fila[1]);
        }

        return conteos;
    }

    // Sumar los conteos registrados
    private long sumarConteos(Map<String, Long> conteos) {

        return conteos.values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();
    }
}
