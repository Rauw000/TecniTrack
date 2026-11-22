package com.tecnitrack.repository;

import com.tecnitrack.domain.HistorialAsignacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistorialAsignacionRepository
        extends JpaRepository<HistorialAsignacion, Long> {

    List<HistorialAsignacion>
            findByOrden_IdOrdenOrderByFechaCambioDesc(Long idOrden);
}
