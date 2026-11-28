package com.tecnitrack.repository;

import com.tecnitrack.domain.TokenRecuperacion;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface TokenRecuperacionRepository
        extends JpaRepository<TokenRecuperacion, Long> {

    // Buscar un token mediante su hash
    Optional<TokenRecuperacion> findByTokenHash(String tokenHash);

    // Bloquear el token mientras se restablece la contraseña
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TokenRecuperacion> findWithLockByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<TokenRecuperacion> findByUsuario_IdUsuarioAndUtilizadoFalse(
            Long idUsuario);

    boolean existsByUsuario_IdUsuarioAndUtilizadoFalseAndFechaExpiracionAfter(
            Long idUsuario,
            LocalDateTime fechaLimite);
    // Obtener el ID del usuario asociado al token

    @Query("SELECT t.usuario.idUsuario FROM TokenRecuperacion t "
            + "WHERE t.tokenHash = :tokenHash")
    Optional<Long> buscarIdUsuarioPorTokenHash(
            @Param("tokenHash") String tokenHash);

}
