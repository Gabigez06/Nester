package es.uclm.Nester.service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.Nester.domain.Payment;
import es.uclm.Nester.domain.Payment.Method;
import es.uclm.Nester.domain.Payment.SimulatedResult;
import es.uclm.Nester.domain.Payment.Status;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.repository.PaymentRepository;
import es.uclm.Nester.repository.RentalRequestRepository;

@Service
public class PaymentService {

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
        if (!isAwaitingPayment(request.getStatus())
                && request.getStatus() != RentalRequest.Status.CONFIRMADA) {
            throw new IllegalArgumentException(
                    "El propietario todavía no ha aprobado esta solicitud.");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public Optional<Payment> getPaymentForRequest(Long requestId) {
        return paymentRepository.findByRentalRequestId(requestId);
    }

    @Transactional
    public Payment pay(
            Long requestId,
            User tenant,
            Method method,
            String cardholder,
            String cardNumber,
            String cardExpiry,
            String cardSecurityCode,
            String paypalEmail) {
        if (method == null) {
            throw new IllegalArgumentException("Selecciona un método de pago.");
        }

        RentalRequest request = findRequestForTenant(requestId, tenant, true);
        if (request.getStatus() == RentalRequest.Status.CONFIRMADA) {
            throw new IllegalArgumentException("Esta solicitud ya está pagada.");
        }
        if (!isAwaitingPayment(request.getStatus())) {
            throw new IllegalArgumentException(
                    "El propietario todavía no ha aprobado esta solicitud.");
        }
        if (request.getStatus() == RentalRequest.Status.PENDIENTE_PAGO
                && (request.getPaymentDeadline() == null
                        || !request.getPaymentDeadline().isAfter(LocalDateTime.now()))) {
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
                cardholder,
                cardNumber,
                cardExpiry,
                cardSecurityCode,
                paypalEmail);

        if (payment.getId() != null) {
            payment.startRetry(method);
        }

        paymentRepository.save(payment);

        if (result == SimulatedResult.FALLIDO) {
            payment.fail();
            return paymentRepository.save(payment);
        }

        // Pago simulado: la integración real con una pasarela queda fuera del alcance.
        payment.complete();
        request.confirm();
        rentalRequestRepository.save(request);
        userNotificationService.notifyOwnerOfConfirmedReservation(request);
        return paymentRepository.save(payment);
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

    private boolean isAwaitingPayment(RentalRequest.Status status) {
        return status == RentalRequest.Status.PENDIENTE_PAGO;
    }
}
