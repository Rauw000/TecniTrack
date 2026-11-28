package com.tecnitrack.repository;

import com.tecnitrack.domain.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    long countByRol_NombreAndActivoTrue(String nombreRol);

    // Contar todos los usuarios activos
    long countByActivoTrue();

    // Obtener todos los usuarios activos
    List<Usuario> findByActivoTrue();

    // Bloquear el registro del rol Administrador
    // durante operaciones que afectan a los administradores
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rol r WHERE r.nombre = 'Administrador'")
    Optional<com.tecnitrack.domain.Rol> bloquearRolAdministrador();

    // Bloquear un usuario mediante su ID
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.idUsuario = :idUsuario")
    Optional<Usuario> buscarUsuarioParaActualizacion(
            @Param("idUsuario") Long idUsuario);

// Bloquear un usuario mediante su correo
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.correo = :correo")
    Optional<Usuario> buscarUsuarioPorCorreoParaActualizacion(
            @Param("correo") String correo);

}
