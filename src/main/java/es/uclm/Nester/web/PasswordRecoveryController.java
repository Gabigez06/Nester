package es.uclm.nester.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.service.PasswordRecoveryService;
import es.uclm.nester.service.PasswordRecoveryService.InvalidResetLinkException;
import es.uclm.nester.service.PasswordRecoveryService.ResetAccount;

@Controller
public class PasswordRecoveryController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordRecoveryController.class);

    private final PasswordRecoveryService recovery;

    public PasswordRecoveryController(PasswordRecoveryService recovery) {
        this.recovery = recovery;
    }

    @GetMapping("/recuperar-contrasena")
    public String showRecoveryForm() {
        return "recuperar-contrasena";
    }

    @PostMapping("/recuperar-contrasena")
    public String requestLink(@RequestParam(defaultValue = "") String email, RedirectAttributes redirectAttributes) {
        try {
            recovery.requestLink(email);
        } catch (TaskRejectedException exception) {
            LOGGER.warn("La cola de correos de recuperación está llena.");
        }

        redirectAttributes.addFlashAttribute("message",
                "Si existe una cuenta con ese correo, recibirás un enlace para restablecer la contraseña.");
        return "redirect:/recuperar-contrasena";
    }

    @GetMapping("/restablecer-contrasena")
    public String showResetForm(@RequestParam(required = false) String token, Model model,
            HttpServletResponse response, RedirectAttributes redirectAttributes) {
        protectResponse(response);
        if (!recovery.isValidLink(token)) {
            return invalidLink(redirectAttributes);
        }

        model.addAttribute("token", token);
        return "restablecer-contrasena";
    }

    @PostMapping("/restablecer-contrasena")
    public String resetPassword(@RequestParam(required = false) String token, @RequestParam String password,
            @RequestParam String repeatedPassword, Model model, HttpServletRequest request,
            HttpServletResponse response, RedirectAttributes redirectAttributes) {
        protectResponse(response);
        try {
            ResetAccount resetAccount = recovery.resetPassword(token, password, repeatedPassword);
            HttpSession session = request.getSession(false);
            if (session != null
                    && session.getAttribute("usuarioLogueado") instanceof AuthenticatedUserSession activeUser
                    && activeUser.userId().equals(resetAccount.userId())) {
                session.invalidate();
            }

            queuePasswordChangedNotice(resetAccount.email());

            redirectAttributes.addFlashAttribute("message", "Contraseña cambiada. Inicia sesión con la nueva.");
            return "redirect:/login";
        } catch (InvalidResetLinkException exception) {
            return invalidLink(redirectAttributes);
        } catch (IllegalArgumentException exception) {
            if (!recovery.isValidLink(token)) {
                return invalidLink(redirectAttributes);
            }

            model.addAttribute("token", token);
            model.addAttribute("error", exception.getMessage());
            return "restablecer-contrasena";
        }
    }

    private void queuePasswordChangedNotice(String email) {
        try {
            recovery.sendPasswordChangedNotice(email);
        } catch (TaskRejectedException exception) {
            LOGGER.warn("No se pudo programar el aviso de cambio de contraseña.");
        }
    }

    private static void protectResponse(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }

    private static String invalidLink(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "El enlace ha caducado o ya se ha utilizado. Solicita otro.");
        return "redirect:/recuperar-contrasena";
    }
}
