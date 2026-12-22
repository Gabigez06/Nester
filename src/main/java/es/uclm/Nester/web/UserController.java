package es.uclm.nester.web;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.util.WebUtils;

import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.service.AuthenticatedUserService;
import es.uclm.nester.service.EmailLoginService;
import es.uclm.nester.service.EmailLoginService.ChallengeUnavailableException;
import es.uclm.nester.service.EmailLoginService.PendingLogin;
import es.uclm.nester.service.RegistrationService;
import es.uclm.nester.service.RegistrationService.InvalidRegistrationLinkException;
import es.uclm.nester.service.UserService;

@Controller
public class UserController {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);
    private static final String INVALID_LINK_MESSAGE =
            "El enlace ha caducado o ya se ha utilizado. Puedes solicitar otro.";
    private static final String ERROR_ATTRIBUTE = "error";
    private static final String EMAIL_ATTRIBUTE = "email";
    private static final String MESSAGE_ATTRIBUTE = "message";
    private static final String REGISTRATION_REDIRECT = "redirect:/registro";
    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String HOME_REDIRECT = "redirect:/";

    static final String PENDING_LOGIN = "pendingLogin";
    private static final String AUTHENTICATED_USER = "usuarioLogueado";
    private static final String VERIFY_LOGIN = "redirect:/login/verificar";

    private final UserService userService;
    private final RegistrationService registrationService;
    private final EmailLoginService emailLoginService;
    private final AuthenticatedUserService authenticatedUserService;

    public UserController(UserService userService, RegistrationService registrationService,
            EmailLoginService emailLoginService, AuthenticatedUserService authenticatedUserService) {
        this.userService = userService;
        this.registrationService = registrationService;
        this.emailLoginService = emailLoginService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @GetMapping("/registro")
    public String showRegistrationForm() {
        return "registro";
    }

    @PostMapping("/registro")
    public String requestRegistration(@RequestParam String email, RedirectAttributes redirectAttributes) {
        boolean invalidEmail = false;
        try {
            registrationService.requestConfirmation(email);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            invalidEmail = true;
        } catch (MailException exception) {
            LOGGER.warn("No se pudo enviar un correo de confirmación de registro.");
        } catch (DataIntegrityViolationException exception) {
            // Otra solicitud simultánea puede haber creado ya el registro pendiente.
            LOGGER.debug("Se produjo un conflicto al guardar una solicitud de registro.");
        }

        if (!invalidEmail) {
            redirectAttributes.addFlashAttribute(EMAIL_ATTRIBUTE, email);
            redirectAttributes.addFlashAttribute(MESSAGE_ATTRIBUTE,
                    "Si se puede registrar esta dirección, recibirás un enlace. "
                            + "Si ya lo solicitaste, espera un minuto antes de reenviarlo.");
        }
        return REGISTRATION_REDIRECT;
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

        model.addAttribute(EMAIL_ATTRIBUTE, email.get());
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
            redirectAttributes.addFlashAttribute(MESSAGE_ATTRIBUTE, "Tu cuenta está lista. Ya puedes iniciar sesión.");
            return LOGIN_REDIRECT;
        } catch (InvalidRegistrationLinkException exception) {
            return invalidLink(redirectAttributes);
        } catch (IllegalArgumentException exception) {
            Optional<String> email = registrationService.findPendingEmail(token);
            if (email.isEmpty()) {
                return invalidLink(redirectAttributes);
            }

            model.addAttribute(EMAIL_ATTRIBUTE, email.get());
            model.addAttribute("token", token);
            model.addAttribute("name", name);
            model.addAttribute("surname", surname);
            model.addAttribute("phone", phone);
            model.addAttribute("role", role.name());
            model.addAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            return "confirmar-registro";
        }
    }

    private static void protectConfirmationResponse(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }

    private static String invalidLink(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, INVALID_LINK_MESSAGE);
        return REGISTRATION_REDIRECT;
    }

    @GetMapping("/login")
    public String showLoginForm(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && authenticatedUserService.isAuthenticated(session)) {
            return HOME_REDIRECT;
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        synchronized (WebUtils.getSessionMutex(session)) {
            if (authenticatedUserService.isAuthenticated(session)) {
                return HOME_REDIRECT;
            }

            try {
                User user = userService.login(email, password);
                PendingLogin pending = pendingLogin(session);
                if (pending != null && pending.userId().equals(user.getId()) && emailLoginService.isPending(pending)) {
                    return VERIFY_LOGIN;
                }

                PendingLogin newPending = emailLoginService.start(user);
                request.changeSessionId();
                session.setAttribute(PENDING_LOGIN, newPending);
                return VERIFY_LOGIN;
            } catch (IllegalArgumentException | ChallengeUnavailableException exception) {
                redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            } catch (MailException exception) {
                LOGGER.warn("No se pudo enviar un código de inicio de sesión.");
                redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, "No se pudo enviar el código. Inténtalo de nuevo.");
            }
            return LOGIN_REDIRECT;
        }
    }

    @GetMapping("/login/verificar")
    public String showLoginVerification(
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        protectConfirmationResponse(response);
        HttpSession session = request.getSession(false);
        if (session == null) {
            return restartLogin(redirectAttributes);
        }

        synchronized (WebUtils.getSessionMutex(session)) {
            if (authenticatedUserService.isAuthenticated(session)) {
                return HOME_REDIRECT;
            }

            PendingLogin pending = pendingLogin(session);
            if (pending == null || !emailLoginService.isPending(pending)) {
                session.removeAttribute(PENDING_LOGIN);
                return restartLogin(redirectAttributes);
            }
            return "verificar-login";
        }
    }

    @PostMapping("/login/verificar")
    public String verifyLogin(
            @RequestParam(required = false) String code,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        protectConfirmationResponse(response);
        HttpSession session = request.getSession(false);
        if (session == null) {
            return restartLogin(redirectAttributes);
        }

        synchronized (WebUtils.getSessionMutex(session)) {
            if (authenticatedUserService.isAuthenticated(session)) {
                return HOME_REDIRECT;
            }

            PendingLogin pending = pendingLogin(session);
            if (pending == null) {
                return restartLogin(redirectAttributes);
            }

            Optional<User> verifiedUser = emailLoginService.verify(pending, code);
            if (verifiedUser.isEmpty()) {
                redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, "Código incorrecto. Comprueba el último correo recibido.");
                return VERIFY_LOGIN;
            }

            Object notificationId = session.getAttribute(UserNotificationController.PENDING_NOTIFICATION_ID);
            session.removeAttribute(UserNotificationController.PENDING_NOTIFICATION_ID);
            session.removeAttribute(PENDING_LOGIN);
            request.changeSessionId();
            User verified = verifiedUser.get();
            request.getSession(true).setAttribute(
                    AUTHENTICATED_USER,
                    AuthenticatedUserSession.from(verified));
            if (notificationId instanceof Long id) {
                return "redirect:/notificaciones/" + id;
            }
            return HOME_REDIRECT;
        }
    }

    @PostMapping("/login/reenviar")
    public String resendLoginCode(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return restartLogin(redirectAttributes);
        }

        synchronized (WebUtils.getSessionMutex(session)) {
            if (authenticatedUserService.isAuthenticated(session)) {
                return HOME_REDIRECT;
            }

            PendingLogin pending = pendingLogin(session);
            if (pending == null) {
                return restartLogin(redirectAttributes);
            }

            try {
                emailLoginService.resend(pending);
                redirectAttributes.addFlashAttribute(MESSAGE_ATTRIBUTE, "Hemos enviado un código nuevo.");
            } catch (ChallengeUnavailableException exception) {
                redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            } catch (MailException exception) {
                LOGGER.warn("No se pudo reenviar un código de inicio de sesión.");
                redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, "No se pudo reenviar el código. Inténtalo de nuevo.");
            }
            return VERIFY_LOGIN;
        }
    }

    private static PendingLogin pendingLogin(HttpSession session) {
        return (PendingLogin) session.getAttribute(PENDING_LOGIN);
    }

    private static String restartLogin(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE,
                "La verificación ya no está disponible. Introduce de nuevo tu correo y contraseña.");
        return LOGIN_REDIRECT;
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return HOME_REDIRECT;
    }
}
