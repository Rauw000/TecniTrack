package com.tecnitrack.repository;

import com.tecnitrack.domain.Valoracion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;

@Repository
public interface ValoracionRepository extends JpaRepository<Valoracion, Long> {

    // Verificar si una orden ya fue valorada
    boolean existsByOrden_IdOrden(Long idOrden);

    // Consultar la valoración de una orden
    Optional<Valoracion> findByOrden_IdOrden(Long idOrden);

    // Consultar las valoraciones de un cliente
    List<Valoracion> findByCliente_IdUsuarioOrderByFechaValoracionDesc(
            Long idUsuario);

    // Consultar las valoraciones más recientes
    List<Valoracion> findTop5ByOrderByFechaValoracionDesc();

    // Cantidad de valoraciones por calificación
    long countByCalificacion(Integer calificacion);

    // Obtener todas las valoraciones
    List<Valoracion> findAllByOrderByFechaValoracionDesc();

    // Calcular el promedio directamente en la base de datos
    @Query("SELECT AVG(v.calificacion) FROM Valoracion v")
    Double obtenerPromedioCalificaciones();

}
