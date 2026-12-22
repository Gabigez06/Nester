package es.uclm.Nester.web;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.Payment;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.PaymentDataValidationException;
import es.uclm.Nester.service.PaymentService;
import es.uclm.Nester.service.AuthenticatedUserService;

@Controller
public class PaymentController {

    private static final DateTimeFormatter PAYMENT_DEADLINE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PaymentService paymentService;
    private final AuthenticatedUserService authenticatedUserService;

    public PaymentController(
            PaymentService paymentService,
            AuthenticatedUserService authenticatedUserService) {
        this.paymentService = paymentService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @GetMapping("/pagos/{requestId}")
    public String showPayment(
            @PathVariable Long requestId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        User tenant = getTenantFromSession(session);
        if (tenant == null) {
            return "redirect:/login";
        }

        try {
            populatePaymentPage(requestId, tenant, model, new PaymentForm());
            return "pago";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/notificaciones";
        }
    }

    @PostMapping("/pagos/{requestId}")
    public String pay(
            @PathVariable Long requestId,
            @ModelAttribute("form") PaymentForm form,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        User tenant = getTenantFromSession(session);
        if (tenant == null) {
            return "redirect:/login";
        }

        try {
            Payment.Method method;
            try {
                method = Payment.Method.valueOf(form.getMethod());
            } catch (IllegalArgumentException | NullPointerException exception) {
                throw new PaymentDataValidationException("Selecciona un método de pago.");
            }

            Payment payment = paymentService.pay(
                    requestId,
                    tenant,
                    method,
                    form.getCardholder(),
                    form.getCardNumber(),
                    form.getCardExpiry(),
                    form.getCardSecurityCode(),
                    form.getPaypalEmail());
            if (payment.getStatus() == Payment.Status.FALLIDO) {
                model.addAttribute(
                        "error",
                        "La pasarela simulada ha rechazado el pago. Puedes revisar los datos e intentarlo de nuevo.");
                populatePaymentPage(requestId, tenant, model, form);
                return "pago";
            }

            RentalRequest updatedRequest = payment.getRentalRequest();
            if (updatedRequest.getStatus() == RentalRequest.Status.SOLICITADA) {
                redirectAttributes.addFlashAttribute(
                        "success",
                        "Pago completado. Tu solicitud está pendiente de aprobación por el propietario.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "success",
                        "Pago completado. Tu reserva está confirmada.");
            }
            return "redirect:/notificaciones";
        } catch (PaymentDataValidationException exception) {
            model.addAttribute("error", exception.getMessage());
            try {
                populatePaymentPage(requestId, tenant, model, form);
                return "pago";
            } catch (IllegalArgumentException pageException) {
                redirectAttributes.addFlashAttribute("error", pageException.getMessage());
                return "redirect:/notificaciones";
            }
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/pagos/" + requestId;
        }
    }

    private void populatePaymentPage(
            Long requestId,
            User tenant,
            Model model,
            PaymentForm form) {
        RentalRequest request = paymentService.getRequestForPaymentPage(requestId, tenant);
        model.addAttribute("solicitud", request);
        model.addAttribute(
                "fechaLimitePago",
                request.getPaymentDeadline() == null
                        ? null
                        : request.getPaymentDeadline().format(PAYMENT_DEADLINE_FORMAT));
        model.addAttribute("metodosPago", Payment.Method.values());
        model.addAttribute(
                "pago",
                paymentService.getPaymentForRequest(requestId, tenant).orElse(null));
        model.addAttribute(
                "plazoPagoVencido",
                request.getStatus() == RentalRequest.Status.PENDIENTE_PAGO
                        && (request.getPaymentDeadline() == null
                                || !request.getPaymentDeadline().isAfter(LocalDateTime.now())));
        model.addAttribute("form", form);
    }

    private User getTenantFromSession(HttpSession session) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user != null
                && user.getRole() == UserRole.INQUILINO) {
            return user;
        }
        return null;
    }
}