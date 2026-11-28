package com.tecnitrack.service;

import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import com.tecnitrack.domain.Valoracion;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import com.tecnitrack.repository.ValoracionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ValoracionService {

    private final ValoracionRepository valoracionRepository;
    private final OrdenReparacionRepository ordenRepository;
    private final UsuarioRepository usuarioRepository;

    public ValoracionService(
            ValoracionRepository valoracionRepository,
            OrdenReparacionRepository ordenRepository,
            UsuarioRepository usuarioRepository) {

        this.valoracionRepository = valoracionRepository;
        this.ordenRepository = ordenRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Valoracion registrarValoracion(
            Long idOrden,
            String correoCliente,
            Integer calificacion,
            String comentario) {

        // Verificar que el cliente exista y esté activo
        Usuario cliente = usuarioRepository
                .buscarUsuarioPorCorreoParaActualizacion(correoCliente)
                .orElseThrow(() -> new IllegalArgumentException(
                "El cliente no existe."));

        if (!Boolean.TRUE.equals(cliente.getActivo())
                || cliente.getRol() == null
                || !"Cliente".equals(cliente.getRol().getNombre())) {

            throw new IllegalArgumentException(
                    "Solo los clientes activos pueden valorar servicios.");
        }

        // Validar la calificación
        if (calificacion == null
                || calificacion < 1
                || calificacion > 5) {

            throw new IllegalArgumentException(
                    "La calificación debe estar entre 1 y 5 estrellas.");
        }

        // Buscar la orden
        OrdenReparacion orden = ordenRepository
                .buscarOrdenParaAsignacion(idOrden)
                .orElseThrow(() -> new IllegalArgumentException(
                "La orden de reparación no existe."));

        // Verificar que la orden pertenezca al cliente
        if (orden.getEquipo() == null
                || orden.getEquipo().getCliente() == null
                || !cliente.getIdUsuario().equals(
                        orden.getEquipo().getCliente().getIdUsuario())) {

            throw new IllegalArgumentException(
                    "No podés valorar una orden que no te pertenece.");
        }

        // Solo permitir valorar órdenes finalizadas
        String estado = orden.getEstadoActual();

        if (!"Entregado".equals(estado)
                && !"Devuelto sin reparación".equals(estado)) {

            throw new IllegalArgumentException(
                    "Solo podés valorar reparaciones finalizadas.");
        }

        // Evitar valoraciones duplicadas
        if (valoracionRepository.existsByOrden_IdOrden(idOrden)) {

            throw new IllegalArgumentException(
                    "Esta orden ya tiene una valoración registrada.");
        }

        // Validar comentario
        String comentarioLimpio = comentario == null
                ? ""
                : comentario.trim();

        if (comentarioLimpio.length() > 500) {
            throw new IllegalArgumentException(
                    "El comentario no puede superar los 500 caracteres.");
        }

        // Registrar la valoración
        Valoracion valoracion = new Valoracion();

        valoracion.setOrden(orden);
        valoracion.setCliente(cliente);
        valoracion.setCalificacion(calificacion);
        valoracion.setComentario(comentarioLimpio);

        return valoracionRepository.save(valoracion);
    }

    @Transactional(readOnly = true)
    public List<Valoracion> listarValoracionesCliente(
            String correoCliente) {

        Usuario cliente = usuarioRepository.findByCorreo(correoCliente)
                .orElseThrow(() -> new IllegalArgumentException(
                "El cliente no existe."));

        return valoracionRepository
                .findByCliente_IdUsuarioOrderByFechaValoracionDesc(
                        cliente.getIdUsuario());
    }

    @Transactional(readOnly = true)
    public List<Valoracion> listarValoracionesRecientes() {

        return valoracionRepository
                .findTop5ByOrderByFechaValoracionDesc();
    }

    // Total de valoraciones registradas
    @Transactional(readOnly = true)
    public long obtenerTotalValoraciones() {
        return valoracionRepository.count();
    }

    // Promedio general de satisfacción
    @Transactional(readOnly = true)
    public double obtenerPromedioCalificaciones() {

        List<Valoracion> valoraciones
                = valoracionRepository.findAll();

        if (valoraciones.isEmpty()) {
            return 0.0;
        }

        double suma = 0;

        for (Valoracion valoracion : valoraciones) {
            suma += valoracion.getCalificacion();
        }

        return suma / valoraciones.size();
    }

    // Cantidad de valoraciones según las estrellas
    @Transactional(readOnly = true)
    public long contarPorCalificacion(int estrellas) {

        if (estrellas < 1 || estrellas > 5) {
            throw new IllegalArgumentException(
                    "La calificación debe estar entre 1 y 5."
            );
        }

        return valoracionRepository.countByCalificacion(estrellas);
    }

}
