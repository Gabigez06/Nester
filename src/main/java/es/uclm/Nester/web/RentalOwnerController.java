package es.uclm.nester.web;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.service.RentalRequestService;
import es.uclm.nester.service.AuthenticatedUserService;

@Controller
public class RentalOwnerController {

    private final RentalRequestService rentalRequestService;
    private final AuthenticatedUserService authenticatedUserService;

    public RentalOwnerController(
            RentalRequestService rentalRequestService,
            AuthenticatedUserService authenticatedUserService) {
        this.rentalRequestService = rentalRequestService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @GetMapping("/propietario/solicitudes")
    public String showRequests(HttpSession session, Model model) {
        User owner = authenticatedUserService.findUser(session).orElse(null);
        if (owner == null) {
            return "redirect:/login";
        }

        if (owner.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        var solicitudes = rentalRequestService.getRequestsForOwner(owner);
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute(
                "tiempoRestantePorSolicitud",
                PaymentDeadlineCountdown.secondsRemaining(solicitudes));

        return "solicitudes";
    }

    @PostMapping("/propietario/solicitudes/{requestId}/aprobar")
    public String approve(
            @PathVariable Long requestId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User owner = authenticatedUserService.findUser(session).orElse(null);
        if (owner == null) {
            return "redirect:/login";
        }

        if (owner.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        try {
            rentalRequestService.approveRental(requestId, owner);
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Solicitud aprobada.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return "redirect:/propietario/solicitudes";
    }

    @PostMapping("/propietario/solicitudes/{requestId}/rechazar")
    public String reject(
            @PathVariable Long requestId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User owner = authenticatedUserService.findUser(session).orElse(null);
        if (owner == null) {
            return "redirect:/login";
        }

        if (owner.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        try {
            rentalRequestService.rejectRental(requestId, owner);
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Solicitud rechazada.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return "redirect:/propietario/solicitudes";
    }
}
