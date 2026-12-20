package es.uclm.Nester.web;

import java.util.Optional;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.RegistrationService;
import es.uclm.Nester.service.RegistrationService.InvalidRegistrationLinkException;
import es.uclm.Nester.service.UserService;

@Controller
public class UserController {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);
    private static final String INVALID_LINK_MESSAGE =
            "El enlace ha caducado o ya se ha utilizado. Puedes solicitar otro.";

    private final UserService userService;
    private final RegistrationService registrationService;

    public UserController(UserService userService, RegistrationService registrationService) {
        this.userService = userService;
        this.registrationService = registrationService;
    }

    @GetMapping("/registro")
    public String showRegistrationForm() {
        return "registro";
    }

    @PostMapping("/registro")
    public String requestRegistration(@RequestParam String email, RedirectAttributes redirectAttributes) {
        try {
            registrationService.requestConfirmation(email);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/registro";
        } catch (MailException exception) {
            LOGGER.warn("No se pudo enviar un correo de confirmación de registro.");
        } catch (DataIntegrityViolationException exception) {
            // Otra solicitud simultánea puede haber creado ya el registro pendiente.
            LOGGER.debug("Se produjo un conflicto al guardar una solicitud de registro.");
        }

        redirectAttributes.addFlashAttribute("email", email);
        redirectAttributes.addFlashAttribute("message",
                "Si se puede registrar esta dirección, recibirás un enlace. "
                        + "Si ya lo solicitaste, espera un minuto antes de reenviarlo.");
        return "redirect:/registro";
    }

    @GetMapping("/registro/confirmar")
    public String showConfirmationForm(
            @RequestParam(required = false) String token,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        protectConfirmationResponse(response);
        Optional<String> email = registrationService.findPendingEmail(token);
        if (email.isEmpty()) {
            return invalidLink(redirectAttributes);
        }

        model.addAttribute("email", email.get());
        model.addAttribute("token", token);
        return "confirmar-registro";
    }

    @PostMapping("/registro/confirmar")
    public String completeRegistration(
            @RequestParam String token,
            @RequestParam String name,
            @RequestParam String surname,
            @RequestParam String phone,
            @RequestParam String password,
            @RequestParam UserRole role,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        protectConfirmationResponse(response);
        try {
            registrationService.completeRegistration(token, name, surname, phone, password, role);
            redirectAttributes.addFlashAttribute("message", "Tu cuenta está lista. Ya puedes iniciar sesión.");
            return "redirect:/login";
        } catch (InvalidRegistrationLinkException exception) {
            return invalidLink(redirectAttributes);
        } catch (IllegalArgumentException exception) {
            Optional<String> email = registrationService.findPendingEmail(token);
            if (email.isEmpty()) {
                return invalidLink(redirectAttributes);
            }

            model.addAttribute("email", email.get());
            model.addAttribute("token", token);
            model.addAttribute("name", name);
            model.addAttribute("surname", surname);
            model.addAttribute("phone", phone);
            model.addAttribute("role", role.name());
            model.addAttribute("error", exception.getMessage());
            return "confirmar-registro";
        }
    }

    private static void protectConfirmationResponse(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }

    private static String invalidLink(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", INVALID_LINK_MESSAGE);
        return "redirect:/registro";
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        try {
            User user = userService.login(email, password);
            session.setAttribute("usuarioLogueado", user);
            return "redirect:/";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
