package es.uclm.Nester.web;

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

import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.RentalRequestService;
import es.uclm.Nester.service.AuthenticatedUserService;

@Controller
public class RentalRequestController {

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
            return "redirect:/login";
        }

        if (tenant.getRole() != UserRole.INQUILINO) {
            return "redirect:/";
        }

        String destino = "lista".equals(origen)
                ? "redirect:/lista"
                : "redirect:/";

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
                    "error",
                    exception.getMessage());
        }

        return destino;
    }

    @PostMapping("/alquileres/reservar")
    public String reserveImmediately(
            @RequestParam Long propertyId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,
            @RequestParam int guests,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User tenant = authenticatedUserService.findUser(session).orElse(null);
        if (tenant == null) {
            return "redirect:/login";
        }

        if (tenant.getRole() != UserRole.INQUILINO) {
            return "redirect:/";
        }

        try {
            rentalRequestService.reserveImmediately(
                    propertyId,
                    tenant,
                    checkIn,
                    checkOut,
                    guests);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Reserva creada. Ya puedes proceder al pago.");

            return "redirect:/inquilino/reservas";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/inquilino/reservas")
public String showReservations(HttpSession session, Model model) {
    User tenant = authenticatedUserService.findUser(session).orElse(null);
    if (tenant == null) {
        return "redirect:/login";
    }

    if (tenant.getRole() != UserRole.INQUILINO) {
        return "redirect:/";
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
        return "redirect:/login";
    }

    if (tenant.getRole() != UserRole.INQUILINO) {
        return "redirect:/";
    }

    try {
        rentalRequestService.cancelRental(requestId, tenant);
        redirectAttributes.addFlashAttribute(
                "success",
                "Reserva cancelada. Si estaba pagada, se ha registrado el reembolso simulado.");
    } catch (IllegalArgumentException exception) {
        redirectAttributes.addFlashAttribute(
                "error",
                exception.getMessage());
    }

    return "redirect:/inquilino/reservas";
}
}
