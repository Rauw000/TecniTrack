package com.tecnitrack.controller;

import com.tecnitrack.repository.OrdenReparacionRepository;
import com.tecnitrack.repository.UsuarioRepository;
import com.tecnitrack.service.CitaService;
import java.security.Principal;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;

@Controller
public class CitaController {

    private final CitaService servicio;
    private final OrdenReparacionRepository ordenes;
    private final UsuarioRepository usuarios;

    public CitaController(CitaService servicio, OrdenReparacionRepository ordenes,
            UsuarioRepository usuarios) {
        this.servicio = servicio;
        this.ordenes = ordenes;
        this.usuarios = usuarios;
    }

    @GetMapping("/cliente/citas")
    public String cliente(Principal principal, Model model) {
        Long id = usuarios.findByCorreo(principal.getName()).orElseThrow().getIdUsuario();
        model.addAttribute("citas", servicio.misCitas(principal.getName()));
        model.addAttribute("ordenes", ordenes.findByEquipo_Cliente_IdUsuarioOrderByFechaSolicitudDesc(id));
        return "citas/cliente";
    }

    @PostMapping("/cliente/citas")
    public String solicitar(Principal principal, @RequestParam String tipo,
            @RequestParam(required = false) Long idOrden,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHora,
            @RequestParam String motivo, RedirectAttributes ra) {
        try {
            servicio.solicitar(principal.getName(), tipo, idOrden, fechaHora, motivo);
            ra.addFlashAttribute("exito", "Cita solicitada correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cliente/citas";
    }

    @PostMapping("/cliente/citas/{id}/cancelar")
    public String cancelar(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        try {
            servicio.cancelar(id, principal.getName());
            ra.addFlashAttribute("exito", "Cita cancelada.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cliente/citas";
    }

    @GetMapping({"/admin/citas", "/tecnico/citas"})
    public String gestionar(Principal principal, Model model) {
        model.addAttribute("citas", servicio.todas(principal.getName()));
        model.addAttribute("rolRuta", usuarios.findByCorreo(principal.getName()).orElseThrow().getRol().getNombre().equals("Administrador") ? "admin" : "tecnico");
        return "citas/gestion";
    }

    @PostMapping({"/admin/citas/{id}/decidir", "/tecnico/citas/{id}/decidir"})
    public String decidir(@PathVariable Long id, @RequestParam String accion,
            @RequestParam(required = false) String motivoRechazo,
            Principal principal, RedirectAttributes ra) {
        String ruta;
        var usuario = usuarios.findByCorreo(principal.getName()).orElseThrow();
        ruta = "Administrador".equals(usuario.getRol().getNombre()) ? "/admin/citas" : "/tecnico/citas";
        try {
            if (!"confirmar".equals(accion) && !"rechazar".equals(accion)) {
                throw new IllegalArgumentException("Acción inválida.");
            }
            servicio.decidir(id, principal.getName(), "confirmar".equals(accion), motivoRechazo);
            ra.addFlashAttribute("exito", "Cita actualizada correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + ruta;
    }
    // Consultar horarios disponibles para una fecha

    @GetMapping("/cliente/citas/horarios")
    @ResponseBody
    public List<String> horarios(
            Principal principal,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {

        return servicio.horariosDisponibles(
                principal.getName(), fecha);
    }

    @PostMapping("/cliente/citas/{id}/reprogramar")
    public String reprogramar(
            @PathVariable Long id,
            Principal principal,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime nuevaFecha,
            RedirectAttributes ra) {

        try {

            servicio.reprogramar(
                    id, principal.getName(), nuevaFecha);

            ra.addFlashAttribute("exito",
                    "Cita reprogramada correctamente.");

        } catch (IllegalArgumentException e) {

            ra.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/cliente/citas";
    }

    @PostMapping({
        "/admin/citas/{id}/asistencia",
        "/tecnico/citas/{id}/asistencia"
    })
    public String registrarAsistencia(
            @PathVariable Long id,
            @RequestParam String accion,
            Principal principal,
            RedirectAttributes ra) {

        var usuario = usuarios.findByCorreo(principal.getName())
                .orElseThrow();

        String ruta = "Administrador".equals(
                usuario.getRol().getNombre())
                ? "/admin/citas"
                : "/tecnico/citas";

        try {

            if (!"asistio".equals(accion)
                    && !"noAsistio".equals(accion)) {

                throw new IllegalArgumentException(
                        "Acción inválida.");
            }

            servicio.registrarAsistencia(
                    id,
                    principal.getName(),
                    "asistio".equals(accion));

            ra.addFlashAttribute("exito",
                    "Asistencia registrada correctamente.");

        } catch (IllegalArgumentException e) {

            ra.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:" + ruta;
    }
}
