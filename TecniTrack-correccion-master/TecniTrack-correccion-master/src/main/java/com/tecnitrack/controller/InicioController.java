package com.tecnitrack.controller;

import com.tecnitrack.service.ServicioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import com.tecnitrack.repository.UsuarioRepository;
import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.domain.OrdenReparacion;
import com.tecnitrack.domain.Usuario;
import java.util.List;

@Controller
public class InicioController {

    private final ServicioService servicioService;
    private final UsuarioRepository usuarioRepository;
    private final OrdenReparacionRepository ordenReparacionRepository;

    public InicioController(
            ServicioService servicioService,
            UsuarioRepository usuarioRepository,
            OrdenReparacionRepository ordenReparacionRepository) {

        this.servicioService = servicioService;
        this.usuarioRepository = usuarioRepository;
        this.ordenReparacionRepository = ordenReparacionRepository;
    }

    // Página pública
    @GetMapping("/")
    public String mostrarPaginaPublica(Model model) {

        model.addAttribute(
                "servicios",
                servicioService.listarActivos()
        );

        return "pagina-publica";
    }

    // Panel privado después de iniciar sesión
    @GetMapping("/inicio")
    public String mostrarInicio(
            Authentication authentication,
            Model model) {

        model.addAttribute("correo", authentication.getName());

        // Estadísticas exclusivas del administrador
        boolean esAdministrador = authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad
                        -> autoridad.getAuthority().equals("ROLE_Administrador"));

        if (esAdministrador) {

            // Consultar los usuarios activos una sola vez
            List<Usuario> usuariosActivos
                    = usuarioRepository.findByActivoTrue();

            // Consultar todas las órdenes una sola vez
            List<OrdenReparacion> todasOrdenes
                    = ordenReparacionRepository
                            .findAllByOrderByFechaSolicitudDesc();

            // Filtrar órdenes por recibir
            List<OrdenReparacion> ordenesPorRecibir
                    = todasOrdenes.stream()
                            .filter(o -> "Por recibir".equals(
                            o.getEstadoActual()))
                            .toList();

            // Filtrar órdenes recibidas
            List<OrdenReparacion> ordenesRecibidas
                    = todasOrdenes.stream()
                            .filter(o -> "Recibido".equals(
                            o.getEstadoActual()))
                            .toList();

            // Estadísticas generales
            model.addAttribute("usuariosActivos",
                    usuariosActivos.size());

            model.addAttribute("totalOrdenes",
                    todasOrdenes.size());

            model.addAttribute("ordenesPorRecibir",
                    ordenesPorRecibir.size());

            model.addAttribute("ordenesRecibidas",
                    ordenesRecibidas.size());

            // Últimas cinco órdenes
            model.addAttribute("ordenesRecientes",
                    todasOrdenes.stream()
                            .limit(5)
                            .toList());

            // Listas para las ventanas emergentes
            model.addAttribute("listaUsuariosActivos",
                    usuariosActivos);

            model.addAttribute("listaTodasOrdenes",
                    todasOrdenes);

            model.addAttribute("listaOrdenesPorRecibir",
                    ordenesPorRecibir);

            model.addAttribute("listaOrdenesRecibidas",
                    ordenesRecibidas);
        }

        return "inicio";
    }
}
