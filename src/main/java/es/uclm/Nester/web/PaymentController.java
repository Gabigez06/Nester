package es.uclm.nester.web;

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

import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.service.PaymentDataValidationException;
import es.uclm.nester.service.PaymentDetails;
import es.uclm.nester.service.PaymentService;
import es.uclm.nester.service.AuthenticatedUserService;

@Controller
public class PaymentController {

    private static final String ERROR_ATTRIBUTE = "error";
    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String NOTIFICATIONS_REDIRECT = "redirect:/notificaciones";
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
            return LOGIN_REDIRECT;
        }

        try {
            populatePaymentPage(requestId, tenant, model, new PaymentForm());
            return "pago";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            return NOTIFICATIONS_REDIRECT;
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
            return LOGIN_REDIRECT;
        }
        try {
            return completePayment(requestId, form, tenant, model, redirectAttributes);
        } catch (PaymentDataValidationException exception) {
            return handlePaymentValidationFailure(requestId, form, tenant, model, redirectAttributes, exception);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            return "redirect:/pagos/" + requestId;
        }
    }

    private String completePayment(
            Long requestId,
            PaymentForm form,
            User tenant,
            Model model,
            RedirectAttributes redirectAttributes) {
        Payment.Method method;
        try {
            method = Payment.Method.valueOf(form.getMethod());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new PaymentDataValidationException("Selecciona un método de pago.");
        }

        Payment payment = submitPayment(requestId, tenant, method, form);
        if (payment.getStatus() == Payment.Status.FALLIDO) {
            model.addAttribute(
                    ERROR_ATTRIBUTE,
                    "La pasarela simulada ha rechazado el pago. Puedes revisar los datos e intentarlo de nuevo.");
            populatePaymentPage(requestId, tenant, model, form);
            return "pago";
        }

        String successMessage = payment.getRentalRequest().getStatus() == RentalRequest.Status.SOLICITADA
                ? "Pago completado. Tu solicitud está pendiente de aprobación por el propietario."
                : "Pago completado. Tu reserva está confirmada.";
        redirectAttributes.addFlashAttribute("success", successMessage);
        return NOTIFICATIONS_REDIRECT;
    }

    private String handlePaymentValidationFailure(
            Long requestId,
            PaymentForm form,
            User tenant,
            Model model,
            RedirectAttributes redirectAttributes,
            PaymentDataValidationException exception) {
        model.addAttribute(ERROR_ATTRIBUTE, exception.getMessage());
        try {
            populatePaymentPage(requestId, tenant, model, form);
            return "pago";
        } catch (IllegalArgumentException pageException) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, pageException.getMessage());
            return NOTIFICATIONS_REDIRECT;
        }
    }
    private Payment submitPayment(
            Long requestId, User tenant, Payment.Method method, PaymentForm form) {
        return paymentService.pay(
                requestId,
                tenant,
                new PaymentDetails(
                        method,
                        form.getCardholder(),
                        form.getCardNumber(),
                        form.getCardExpiry(),
                        form.getCardSecurityCode(),
                        form.getPaypalEmail()));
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
