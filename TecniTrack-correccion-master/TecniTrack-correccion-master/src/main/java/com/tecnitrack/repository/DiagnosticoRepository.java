package com.tecnitrack.repository;

import com.tecnitrack.domain.Diagnostico;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DiagnosticoRepository
        extends JpaRepository<Diagnostico, Long> {

    // Consultar el diagnóstico de una orden
    Optional<Diagnostico> findByOrden_IdOrden(Long idOrden);

    // Verificar si una orden ya tiene diagnóstico
    boolean existsByOrden_IdOrden(Long idOrden);
}
