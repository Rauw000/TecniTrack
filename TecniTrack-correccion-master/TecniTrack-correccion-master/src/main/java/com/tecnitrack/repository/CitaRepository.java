package com.tecnitrack.repository;

import com.tecnitrack.domain.Cita;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByCliente_IdUsuarioOrderByFechaHoraDesc(Long idCliente);

    List<Cita> findAllByOrderByFechaHoraAsc();

    boolean existsByHorarioConfirmado(LocalDateTime fechaHora);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cita c where c.idCita = :id")
    Optional<Cita> buscarParaDecision(@Param("id") Long id);
}
