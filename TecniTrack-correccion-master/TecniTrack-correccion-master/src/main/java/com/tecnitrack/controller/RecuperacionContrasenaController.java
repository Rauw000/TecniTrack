package com.tecnitrack.controller;

import com.tecnitrack.service.RecuperacionContrasenaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RecuperacionContrasenaController {

    private final RecuperacionContrasenaService recuperacionService;

    public RecuperacionContrasenaController(
            RecuperacionContrasenaService recuperacionService) {
        this.recuperacionService = recuperacionService;
    }

    // Mostrar formulario para solicitar recuperación
    @GetMapping("/recuperar-contrasena")
    public String mostrarRecuperacion() {
        return "recuperar-contrasena";
    }

    // Enviar enlace de recuperación
    @PostMapping("/recuperar-contrasena")
    public String solicitarRecuperacion(
            @RequestParam String correo,
            RedirectAttributes redirectAttributes) {

        try {
            recuperacionService.solicitarRecuperacion(correo);

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Si el correo está registrado y la cuenta está activa, "
                    + "recibirás un enlace de recuperación.");

        } catch (IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No fue posible procesar la solicitud en este momento. "
                    + "Intentá nuevamente más tarde.");
        }

        return "redirect:/recuperar-contrasena";
    }

    // Mostrar formulario para establecer contraseña nueva
    @GetMapping("/restablecer-contrasena")
    public String mostrarRestablecimiento(
            @RequestParam(required = false) String token,
            Model model) {

        boolean valido = recuperacionService.tokenValido(token);

        model.addAttribute("tokenValido", valido);
        model.addAttribute("token", token);

        return "restablecer-contrasena";
    }

    // Guardar la nueva contraseña
    @PostMapping("/restablecer-contrasena")
    public String restablecerContrasena(
            @RequestParam String token,
            @RequestParam String nuevaContrasena,
            @RequestParam String confirmarContrasena,
            RedirectAttributes redirectAttributes) {

        try {
            recuperacionService.restablecerContrasena(
                    token,
                    nuevaContrasena,
                    confirmarContrasena);

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Tu contraseña se actualizó correctamente. "
                    + "Ya podés iniciar sesión.");

            return "redirect:/login";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());

            return "redirect:/restablecer-contrasena?token=" + token;
        }
    }
}
