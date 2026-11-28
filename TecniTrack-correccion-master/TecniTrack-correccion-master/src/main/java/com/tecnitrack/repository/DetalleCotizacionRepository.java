package com.tecnitrack.repository;

import com.tecnitrack.domain.DetalleCotizacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetalleCotizacionRepository
        extends JpaRepository<DetalleCotizacion, Long> {

    // Consultar los conceptos de una cotización
    List<DetalleCotizacion> findByCotizacion_IdCotizacion(
            Long idCotizacion);

    // Eliminar los conceptos de una cotización
    void deleteByCotizacion_IdCotizacion(Long idCotizacion);
}
