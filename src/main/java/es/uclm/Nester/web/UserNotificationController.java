package es.uclm.Nester.web;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.UserNotification;
import es.uclm.Nester.service.UserNotificationService;
import es.uclm.Nester.service.AuthenticatedUserService;

@Controller
public class UserNotificationController {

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
            return "redirect:/login";
        }

        var notificaciones = notificationService.getNotificationsFor(user);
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
            return "redirect:/login";
        }

        try {
            notificationService.markAsRead(notificationId, user);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return "redirect:/notificaciones";
    }
}
