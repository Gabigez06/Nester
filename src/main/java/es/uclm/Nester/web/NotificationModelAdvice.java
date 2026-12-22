package es.uclm.Nester.web;

import jakarta.servlet.http.HttpSession;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.UserNotificationService;
import es.uclm.Nester.service.AuthenticatedUserService;

@ControllerAdvice
public class NotificationModelAdvice {

    private final UserNotificationService notificationService;
    private final AuthenticatedUserService authenticatedUserService;

    public NotificationModelAdvice(
            UserNotificationService notificationService,
            AuthenticatedUserService authenticatedUserService) {
        this.notificationService = notificationService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @ModelAttribute
    public void addNotificationData(Model model, HttpSession session) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user != null) {
            model.addAttribute("hayUsuarioLogueado", true);
            model.addAttribute(
                    "notificacionesNoLeidas",
                    notificationService.countUnreadFor(user));
            model.addAttribute(
                    "esPropietario",
                    user.getRole() == UserRole.PROPIETARIO);
            model.addAttribute(
                    "esInquilino",
                    user.getRole() == UserRole.INQUILINO);
        } else {
            model.addAttribute("hayUsuarioLogueado", false);
            model.addAttribute("notificacionesNoLeidas", 0);
            model.addAttribute("esPropietario", false);
            model.addAttribute("esInquilino", false);
        }
    }
}
