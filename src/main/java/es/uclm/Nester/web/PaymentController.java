package es.uclm.Nester.web;

import java.time.LocalDateTime;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.Payment;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.PaymentService;

@Controller
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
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
            var request = paymentService.getRequestForPaymentPage(requestId, tenant);
            model.addAttribute(
                    "solicitud",
                    request);
            model.addAttribute("metodosPago", Payment.Method.values());
            model.addAttribute(
                    "pago",
                    paymentService.getPaymentForRequest(requestId).orElse(null));
            model.addAttribute(
                    "plazoPagoVencido",
                    request.getStatus() == RentalRequest.Status.PENDIENTE_PAGO
                            && (request.getPaymentDeadline() == null
                                    || !request.getPaymentDeadline().isAfter(LocalDateTime.now())));
            return "pago";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/notificaciones";
        }
    }

    @PostMapping("/pagos/{requestId}")
    public String pay(
            @PathVariable Long requestId,
            @RequestParam Payment.Method method,
            @RequestParam Payment.SimulatedResult result,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User tenant = getTenantFromSession(session);
        if (tenant == null) {
            return "redirect:/login";
        }

        try {
            Payment payment = paymentService.pay(
                    requestId,
                    tenant,
                    method,
                    result);
            if (payment.getStatus() == Payment.Status.FALLIDO) {
                return "redirect:/pagos/" + requestId;
            }

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Pago completado. Tu reserva está confirmada.");
            return "redirect:/notificaciones";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/pagos/" + requestId;
        }
    }

    private User getTenantFromSession(HttpSession session) {
        Object usuarioSesion = session.getAttribute("usuarioLogueado");
        if (usuarioSesion instanceof User user
                && user.getRole() == UserRole.INQUILINO) {
            return user;
        }
        return null;
    }
}
