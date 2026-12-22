package es.uclm.nester.web;

import java.time.LocalDate;

import jakarta.servlet.http.HttpSession;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.service.RentalRequestService;
import es.uclm.nester.service.AuthenticatedUserService;

@Controller
public class RentalRequestController {

    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String HOME_REDIRECT = "redirect:/";
    private static final String ERROR_ATTRIBUTE = "error";

    private final RentalRequestService rentalRequestService;
    private final AuthenticatedUserService authenticatedUserService;

    public RentalRequestController(
            RentalRequestService rentalRequestService,
            AuthenticatedUserService authenticatedUserService) {
        this.rentalRequestService = rentalRequestService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @PostMapping("/alquileres/solicitar")
    public String requestRental(
            @RequestParam Long propertyId,
            @RequestParam(required = false) Long roomId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,
            @RequestParam int guests,
            @RequestParam(required = false) String origen,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User tenant = authenticatedUserService.findUser(session).orElse(null);
        if (tenant == null) {
            return LOGIN_REDIRECT;
        }

        if (tenant.getRole() != UserRole.INQUILINO) {
            return HOME_REDIRECT;
        }

        try {
            RentalRequest request = rentalRequestService.requestRental(
                    propertyId,
                    roomId,
                    tenant,
                    checkIn,
                    checkOut,
                    guests);
            if (request.getStatus() == RentalRequest.Status.PENDIENTE_PAGO) {
                return "redirect:/pagos/" + request.getId();
            }
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Solicitud de alquiler enviada al propietario.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    ERROR_ATTRIBUTE,
                    exception.getMessage());
        }

        return redirectToOrigin(origen);
    }

    @PostMapping("/alquileres/reservar")
    public String reserveImmediately(
            @RequestParam Long propertyId,
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,
            @RequestParam int guests,
            @RequestParam(required = false) String origen,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User tenant = authenticatedUserService.findUser(session).orElse(null);
        if (tenant == null) {
            return LOGIN_REDIRECT;
        }

        if (tenant.getRole() != UserRole.INQUILINO) {
            return HOME_REDIRECT;
        }

        try {
            RentalRequest reservation = rentalRequestService.reserveImmediately(
                    propertyId,
                    roomId,
                    tenant,
                    checkIn,
                    checkOut,
                    guests);

            return "redirect:/pagos/" + reservation.getId();
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    ERROR_ATTRIBUTE,
                    exception.getMessage());
            return redirectToOrigin(origen);
        }
    }

    @GetMapping("/inquilino/reservas")
public String showReservations(HttpSession session, Model model) {
    User tenant = authenticatedUserService.findUser(session).orElse(null);
    if (tenant == null) {
        return LOGIN_REDIRECT;
    }

    if (tenant.getRole() != UserRole.INQUILINO) {
        return HOME_REDIRECT;
    }

    var reservas = rentalRequestService.getUpcomingReservationsForTenant(tenant);
    model.addAttribute("reservas", reservas);
    model.addAttribute(
            "tiempoRestantePorSolicitud",
            PaymentDeadlineCountdown.secondsRemaining(reservas));

    return "mis-reservas";
}

@PostMapping("/inquilino/reservas/{requestId}/cancelar")
public String cancelReservation(
        @PathVariable Long requestId,
        HttpSession session,
        RedirectAttributes redirectAttributes) {
    User tenant = authenticatedUserService.findUser(session).orElse(null);
    if (tenant == null) {
        return LOGIN_REDIRECT;
    }

    if (tenant.getRole() != UserRole.INQUILINO) {
        return HOME_REDIRECT;
    }

    try {
        rentalRequestService.cancelRental(requestId, tenant);
        redirectAttributes.addFlashAttribute(
                "success",
                "Reserva cancelada. Si estaba pagada, se ha registrado el reembolso simulado.");
    } catch (IllegalArgumentException exception) {
        redirectAttributes.addFlashAttribute(
                ERROR_ATTRIBUTE,
                exception.getMessage());
    }

    return "redirect:/inquilino/reservas";
    }

    private String redirectToOrigin(String origen) {
        return "deseos".equals(origen)
                ? "redirect:/lista-deseos"
                : HOME_REDIRECT;
    }
}
