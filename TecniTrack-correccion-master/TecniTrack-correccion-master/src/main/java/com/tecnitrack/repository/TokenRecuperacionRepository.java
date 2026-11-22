package com.tecnitrack.repository;

import com.tecnitrack.domain.TokenRecuperacion;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

@Repository
public interface TokenRecuperacionRepository
        extends JpaRepository<TokenRecuperacion, Long> {

    // Buscar un token mediante su hash
    Optional<TokenRecuperacion> findByTokenHash(String tokenHash);

    // Bloquear el token mientras se restablece la contraseña
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TokenRecuperacion> findWithLockByTokenHash(String tokenHash);

    List<TokenRecuperacion> findByUsuario_IdUsuarioAndUtilizadoFalse(
            Long idUsuario);

    boolean existsByUsuario_IdUsuarioAndUtilizadoFalseAndFechaExpiracionAfter(
            Long idUsuario,
            LocalDateTime fechaLimite);
}
