package es.uclm.Nester.web;

import java.util.List;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.UserNotification;
import es.uclm.Nester.service.UserNotificationService;
import es.uclm.Nester.service.AuthenticatedUserService;

@Controller
public class UserNotificationController {

    static final String PENDING_NOTIFICATION_ID = "pendingNotificationId";
    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String NOTIFICATIONS_REDIRECT = "redirect:/notificaciones";

    private final UserNotificationService notificationService;
    private final AuthenticatedUserService authenticatedUserService;

    public UserNotificationController(
            UserNotificationService notificationService,
            AuthenticatedUserService authenticatedUserService) {
        this.notificationService = notificationService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @GetMapping("/notificaciones")
    public String showNotifications(
            HttpSession session,
            Model model) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        return renderNotifications(notificationService.getNotificationsFor(user), model);
    }

    @GetMapping("/notificaciones/{notificationId}")
    public String showNotification(
            @PathVariable Long notificationId,
            HttpSession session,
            Model model) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            session.setAttribute(PENDING_NOTIFICATION_ID, notificationId);
            return LOGIN_REDIRECT;
        }

        UserNotification notification = notificationService.openForRecipient(notificationId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("detalleNotificacion", true);
        model.addAttribute("notificacionesNoLeidas", notificationService.countUnreadFor(user));
        return renderNotifications(List.of(notification), model);
    }

    private String renderNotifications(List<UserNotification> notificaciones, Model model) {
        model.addAttribute("notificaciones", notificaciones);
        model.addAttribute(
                "tiempoRestantePorSolicitud",
                PaymentDeadlineCountdown.secondsRemaining(
                        notificaciones.stream()
                                .map(UserNotification::getRentalRequest)
                                .toList()));

        return "notificaciones";
    }

    @PostMapping("/notificaciones/{notificationId}/leer")
    public String markAsRead(
            @PathVariable Long notificationId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        try {
            notificationService.markAsRead(notificationId, user);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return NOTIFICATIONS_REDIRECT;
    }

    @PostMapping("/notificaciones/{notificationId}/borrar")
    public String deleteNotification(
            @PathVariable Long notificationId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        try {
            notificationService.deleteForRecipient(notificationId, user);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return NOTIFICATIONS_REDIRECT;
    }
}
