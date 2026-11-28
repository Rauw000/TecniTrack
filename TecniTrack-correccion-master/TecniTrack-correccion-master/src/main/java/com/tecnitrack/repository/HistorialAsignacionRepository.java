package com.tecnitrack.repository;

import com.tecnitrack.domain.HistorialAsignacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface HistorialAsignacionRepository
        extends JpaRepository<HistorialAsignacion, Long> {

    List<HistorialAsignacion>
            findByOrden_IdOrdenOrderByFechaCambioDesc(Long idOrden);

    @Query("SELECT h FROM HistorialAsignacion h "
            + "JOIN FETCH h.orden "
            + "LEFT JOIN FETCH h.tecnicoAnterior "
            + "JOIN FETCH h.tecnicoNuevo "
            + "LEFT JOIN FETCH h.administrador "
            + "WHERE h.orden.idOrden IN :idsOrdenes "
            + "ORDER BY h.fechaCambio DESC")
    List<HistorialAsignacion> buscarHistorialPorOrdenes(
            @Param("idsOrdenes") List<Long> idsOrdenes);
}
