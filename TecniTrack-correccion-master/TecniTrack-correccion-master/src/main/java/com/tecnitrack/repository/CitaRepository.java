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

    // Verificar si el cliente ya tiene una cita activa en ese horario
    boolean existsByCliente_IdUsuarioAndFechaHoraAndEstadoIn(
            Long idCliente,
            LocalDateTime fechaHora,
            List<String> estados);

    @Query("SELECT c.fechaHora FROM Cita c "
            + "WHERE c.fechaHora >= :inicio "
            + "AND c.fechaHora < :fin "
            + "AND (c.horarioConfirmado IS NOT NULL "
            + "OR (c.cliente.idUsuario = :idCliente "
            + "AND c.estado = 'Pendiente'))")
    List<LocalDateTime> buscarHorariosOcupados(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin,
            @Param("idCliente") Long idCliente);
    
    // Estadísticas de citas por estado y rango de fechas
    @Query("SELECT c.estado, COUNT(c) "
            + "FROM Cita c "
            + "WHERE c.fechaHora >= :inicio "
            + "AND c.fechaHora < :fin "
            + "GROUP BY c.estado")
    List<Object[]> contarCitasPorPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin);
}
