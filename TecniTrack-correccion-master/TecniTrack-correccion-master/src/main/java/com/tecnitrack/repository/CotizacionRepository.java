package com.tecnitrack.repository;

import com.tecnitrack.domain.Cotizacion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface CotizacionRepository
        extends JpaRepository<Cotizacion, Long> {

    // Buscar la cotización asociada a una orden
    Optional<Cotizacion> findByOrden_IdOrden(Long idOrden);

    // Verificar si una orden ya tiene cotización
    boolean existsByOrden_IdOrden(Long idOrden);

    // Bloquear una cotización durante operaciones críticas
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cotizacion c WHERE c.orden.idOrden = :idOrden")
    Optional<Cotizacion> buscarCotizacionParaActualizacion(
            @Param("idOrden") Long idOrden);

    // Obtener el ID de la orden sin cargar la cotización
    @Query("SELECT c.orden.idOrden FROM Cotizacion c "
            + "WHERE c.idCotizacion = :idCotizacion")
    Optional<Long> buscarIdOrdenPorIdCotizacion(
            @Param("idCotizacion") Long idCotizacion);
}
