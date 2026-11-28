package com.tecnitrack.repository;

import com.tecnitrack.domain.OrdenReparacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.time.LocalDateTime;

@Repository
public interface OrdenReparacionRepository
        extends JpaRepository<OrdenReparacion, Long> {

    // Consultar órdenes de un cliente
    List<OrdenReparacion>
            findByEquipo_Cliente_IdUsuarioOrderByFechaSolicitudDesc(
                    Long idUsuario);

    // Consultar órdenes según su estado
    List<OrdenReparacion> findByEstadoActual(String estadoActual);

    // Contar órdenes según su estado
    long countByEstadoActual(String estadoActual);

    // Obtener las últimas 5 órdenes registradas
    List<OrdenReparacion> findTop5ByOrderByFechaSolicitudDesc();

    // Buscar una orden por su número único
    boolean existsByNumeroOrden(String numeroOrden);

    // Todas las órdenes ordenadas por fecha
    List<OrdenReparacion> findAllByOrderByFechaSolicitudDesc();

    // Órdenes filtradas por estado
    List<OrdenReparacion> findByEstadoActualOrderByFechaSolicitudDesc(
            String estadoActual);

    // Bloquear una orden mientras se registra su recepción
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdenReparacion o WHERE o.idOrden = :idOrden")
    Optional<OrdenReparacion> buscarOrdenParaRecepcion(
            @Param("idOrden") Long idOrden);

    List<OrdenReparacion> findByTecnico_IdUsuarioOrderByFechaSolicitudDesc(
            Long idUsuario);

    List<OrdenReparacion> findByEstadoActualIn(List<String> estados);

    // Órdenes recibidas que todavía no tienen técnico
    List<OrdenReparacion>
            findByTecnicoIsNullAndEstadoActualOrderByFechaSolicitudAsc(
                    String estadoActual);

    // Bloquear una orden durante la autoasignación
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdenReparacion o WHERE o.idOrden = :idOrden")
    Optional<OrdenReparacion> buscarOrdenParaAsignacion(
            @Param("idOrden") Long idOrden);

    // Verificar si un técnico tiene órdenes pendientes
    boolean existsByTecnico_IdUsuarioAndEstadoActualIn(
            Long idUsuario,
            List<String> estados);

    // Contar las órdenes abiertas agrupadas por técnico
    @Query("SELECT o.tecnico.idUsuario, COUNT(o) "
            + "FROM OrdenReparacion o "
            + "WHERE o.tecnico IS NOT NULL "
            + "AND o.estadoActual IN :estados "
            + "GROUP BY o.tecnico.idUsuario")
    List<Object[]> contarOrdenesAbiertasPorTecnico(
            @Param("estados") List<String> estados);

    // Estadísticas de órdenes por estado y rango de fechas
    @Query("SELECT o.estadoActual, COUNT(o) "
            + "FROM OrdenReparacion o "
            + "WHERE o.fechaSolicitud >= :inicio "
            + "AND o.fechaSolicitud < :fin "
            + "GROUP BY o.estadoActual")
    List<Object[]> contarOrdenesPorPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin);

    // Contar las órdenes agrupadas por estado
    @Query("SELECT o.estadoActual, COUNT(o) "
            + "FROM OrdenReparacion o "
            + "WHERE o.estadoActual IN :estados "
            + "GROUP BY o.estadoActual")
    List<Object[]> contarOrdenesPorEstado(
            @Param("estados") List<String> estados);
}
