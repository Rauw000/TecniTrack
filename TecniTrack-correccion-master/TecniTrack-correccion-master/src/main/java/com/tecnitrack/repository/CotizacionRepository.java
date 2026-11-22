package com.tecnitrack.repository;

import com.tecnitrack.domain.Cotizacion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CotizacionRepository
        extends JpaRepository<Cotizacion, Long> {

    // Buscar la cotización asociada a una orden
    Optional<Cotizacion> findByOrden_IdOrden(Long idOrden);

    // Verificar si una orden ya tiene cotización
    boolean existsByOrden_IdOrden(Long idOrden);
}
