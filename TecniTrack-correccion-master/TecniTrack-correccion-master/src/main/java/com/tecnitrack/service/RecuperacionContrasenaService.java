package com.tecnitrack.service;

import com.tecnitrack.domain.TokenRecuperacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.repository.TokenRecuperacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mail.MailException;

@Service
public class RecuperacionContrasenaService {

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final UsuarioService usuarioService;
    private final JavaMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${spring.mail.username}")
    private String correoRemitente;

    @Value("${app.url-base:http://localhost:8080}")
    private String urlBase;

    public RecuperacionContrasenaService(
            UsuarioRepository usuarioRepository,
            TokenRecuperacionRepository tokenRepository,
            UsuarioService usuarioService,
            JavaMailSender mailSender) {

        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.usuarioService = usuarioService;
        this.mailSender = mailSender;
    }

    // Generar un token aleatorio seguro
    private String generarToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    // Guardar únicamente el hash del token
    private String calcularHash(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "No se pudo calcular el hash del token.", e);
        }
    }

    // Solicitar un enlace de recuperación
    @Transactional
    public void solicitarRecuperacion(String correo) {

        if (correo == null || correo.isBlank()) {
            return;
        }

        var usuarioOptional = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(
                        correo.trim().toLowerCase(java.util.Locale.ROOT));

        if (usuarioOptional.isEmpty()) {
            return;
        }

        Usuario usuario = usuarioOptional.get();

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            return;
        }

        // Limitar a una solicitud cada 60 segundos
        LocalDateTime ahora = LocalDateTime.now();

        boolean solicitudReciente = tokenRepository
                .existsByUsuario_IdUsuarioAndUtilizadoFalseAndFechaExpiracionAfter(
                        usuario.getIdUsuario(),
                        ahora.plusMinutes(29));

        if (solicitudReciente) {
            return;
        }

        String token = generarToken();

        TokenRecuperacion recuperacion = new TokenRecuperacion();
        recuperacion.setUsuario(usuario);
        recuperacion.setTokenHash(calcularHash(token));
        recuperacion.setFechaExpiracion(
                LocalDateTime.now().plusMinutes(30));
        recuperacion.setUtilizado(false);

        tokenRepository.save(recuperacion);

        String enlace = urlBase
                + "/restablecer-contrasena?token=" + token;

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(correoRemitente);
        mensaje.setTo(usuario.getCorreo());
        mensaje.setSubject("Recuperación de contraseña - TecniTrack");
        mensaje.setText(
                "Hola, " + usuario.getNombre() + ".\n\n"
                + "Recibimos una solicitud para restablecer tu contraseña.\n\n"
                + "Abrí el siguiente enlace:\n"
                + enlace + "\n\n"
                + "Este enlace vence en 30 minutos.\n"
                + "Si no solicitaste este cambio, ignorá este correo.\n\n"
                + "Equipo TecniTrack"
        );

        try {
            mailSender.send(mensaje);

        } catch (MailException e) {
            // Eliminar el token si el envío falla
            tokenRepository.delete(recuperacion);

            throw new IllegalStateException(
                    "No fue posible enviar el correo de recuperación. "
                    + "Intentá nuevamente más tarde.", e);
        }
    }

    // Comprobar si el enlace todavía es válido
    @Transactional(readOnly = true)
    public boolean tokenValido(String token) {

        if (token == null || token.isBlank()) {
            return false;
        }

        return tokenRepository.findByTokenHash(calcularHash(token))
                .filter(registro -> !registro.isUtilizado())
                .filter(registro -> registro.getFechaExpiracion()
                .isAfter(LocalDateTime.now()))
                .filter(registro -> Boolean.TRUE.equals(
                registro.getUsuario().getActivo()))
                .isPresent();
    }

    // Restablecer la contraseña y consumir el token
    @Transactional
    public void restablecerContrasena(
            String token,
            String nuevaContrasena,
            String confirmarContrasena) {

        usuarioService.validarContrasena(nuevaContrasena);

        if (!nuevaContrasena.equals(confirmarContrasena)) {
            throw new IllegalArgumentException(
                    "Las contraseñas no coinciden.");
        }

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "El enlace de recuperación no es válido.");
        }
        // Obtener el usuario asociado al token
        Long idUsuarioToken = tokenRepository
                .buscarIdUsuarioPorTokenHash(calcularHash(token))
                .orElseThrow(() -> new IllegalArgumentException(
                "El enlace de recuperación no es válido."));

        // Bloquear al usuario antes de bloquear el token
        Usuario usuario = usuarioRepository
                .buscarUsuarioParaActualizacion(idUsuarioToken)
                .orElseThrow(() -> new IllegalArgumentException(
                "El enlace de recuperación no es válido."));

        TokenRecuperacion registro = tokenRepository
                .findWithLockByTokenHash(calcularHash(token))
                .orElseThrow(() -> new IllegalArgumentException(
                "El enlace de recuperación no es válido."));

        if (registro.isUtilizado()
                || !registro.getFechaExpiracion()
                        .isAfter(LocalDateTime.now())
                || !Boolean.TRUE.equals(usuario.getActivo())) {

            throw new IllegalArgumentException(
                    "El enlace ha vencido o ya fue utilizado.");
        }

        usuarioService.restablecerContrasena(
                registro.getUsuario().getIdUsuario(),
                nuevaContrasena);
    }
}
