package es.uclm.nester.service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Payment.Method;
import es.uclm.nester.domain.Payment.SimulatedResult;
import es.uclm.nester.domain.Payment.Status;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.RentalRequestRepository;

@Service
public class PaymentService {

    public record PaymentDetails(
            Method method,
            String cardholder,
            String cardNumber,
            String cardExpiry,
            String cardSecurityCode,
            String paypalEmail) {

        @Override
        public String toString() {
            return "PaymentDetails[redacted]";
        }
    }

    private final PaymentRepository paymentRepository;
    private final RentalRequestRepository rentalRequestRepository;
    private final SimulatedPaymentGateway simulatedPaymentGateway;
    private final UserNotificationService userNotificationService;

    public PaymentService(
            PaymentRepository paymentRepository,
            RentalRequestRepository rentalRequestRepository,
            SimulatedPaymentGateway simulatedPaymentGateway,
            UserNotificationService userNotificationService) {
        this.paymentRepository = paymentRepository;
        this.rentalRequestRepository = rentalRequestRepository;
        this.simulatedPaymentGateway = simulatedPaymentGateway;
        this.userNotificationService = userNotificationService;
    }

    @Transactional(readOnly = true)
    public RentalRequest getRequestForPaymentPage(
            Long requestId,
            User tenant) {
        RentalRequest request = findRequestForTenant(requestId, tenant, false);
        if (request.getStatus() != RentalRequest.Status.PENDIENTE_PAGO
                && request.getStatus() != RentalRequest.Status.SOLICITADA
                && request.getStatus() != RentalRequest.Status.CONFIRMADA) {
            throw new IllegalArgumentException("Esta solicitud no admite pagos.");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public Optional<Payment> getPaymentForRequest(Long requestId, User tenant) {
        findRequestForTenant(requestId, tenant, false);
        return paymentRepository.findByRentalRequestId(requestId);
    }

    @Transactional
    public Payment pay(Long requestId, User tenant, PaymentDetails details) {
        if (details == null || details.method() == null) {
            throw new IllegalArgumentException("Selecciona un método de pago.");
        }
        Method method = details.method();

        RentalRequest request = findRequestForTenant(requestId, tenant, true);
        if (request.getStatus() != RentalRequest.Status.PENDIENTE_PAGO) {
            throw new IllegalArgumentException(
                    request.getStatus() == RentalRequest.Status.CONFIRMADA
                            || request.getStatus() == RentalRequest.Status.SOLICITADA
                            ? "Esta solicitud ya está pagada."
                            : "Esta solicitud no admite pagos.");
        }
        if (request.getPaymentDeadline() == null
                || !request.getPaymentDeadline().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "El plazo de tres días para pagar esta solicitud ha vencido.");
        }

        Payment payment = paymentRepository
                .findByRentalRequestId(requestId)
                .orElseGet(() -> new Payment(request, method));

        if (payment.getStatus() == Status.COMPLETADO) {
            throw new IllegalArgumentException(
                    "Esta solicitud ya está pagada.");
        }

        SimulatedResult result = simulatedPaymentGateway.process(
                method,
                details.cardholder(),
                details.cardNumber(),
                details.cardExpiry(),
                details.cardSecurityCode(),
                details.paypalEmail());

        if (payment.getId() != null) {
            payment.startRetry(method);
        }

        if (result == SimulatedResult.FALLIDO) {
            payment.fail();
        } else {
            completePayment(payment, request);
        }

        return paymentRepository.save(payment);
    }

    private void completePayment(Payment payment, RentalRequest request) {
        payment.complete();
        boolean requiresApproval = request.isRequiresApproval();
        if (requiresApproval) {
            request.markPaidPendingDecision();
        } else {
            request.confirm();
        }
        rentalRequestRepository.save(request);
        if (!requiresApproval) {
            userNotificationService.notifyOfConfirmation(request);
        }
    }

    private RentalRequest findRequestForTenant(
            Long requestId,
            User tenant,
            boolean lockForUpdate) {
        if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
            throw new IllegalArgumentException(
                    "Solo un inquilino puede realizar este pago.");
        }

        Optional<RentalRequest> requestResult = lockForUpdate
                ? rentalRequestRepository.findByIdForUpdate(requestId)
                : rentalRequestRepository.findById(requestId);
        RentalRequest request = requestResult
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado la solicitud."));

        if (!Objects.equals(request.getTenant().getId(), tenant.getId())) {
            throw new IllegalArgumentException(
                    "Esta solicitud no pertenece a tu cuenta.");
        }

        return request;
    }
}
