package es.uclm.Nester.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.Nester.domain.Payment;
import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.UserNotification;
import es.uclm.Nester.repository.PaymentRepository;
import es.uclm.Nester.repository.PropertyRepository;
import es.uclm.Nester.repository.RentalRequestRepository;
import es.uclm.Nester.repository.UserNotificationRepository;
import es.uclm.Nester.repository.UserRepository;

@SpringBootTest
@Transactional
class PaymentServiceIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private RentalRequestRepository rentalRequestRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private UserNotificationRepository userNotificationRepository;

    @Test
    void approvedPaymentConfirmsRequestAndNotifiesEachRecipientOnce() {
        Reservation reservation = createReservation();

        Payment payment = pay(reservation, "aprobado@nester.test");

        assertEquals(Payment.Status.COMPLETADO, payment.getStatus());
        assertEquals(
                RentalRequest.Status.CONFIRMADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                1L,
                countConfirmations(reservation.owner(), reservation.request().getId()));
        assertEquals(
                1L,
                countConfirmations(reservation.tenant(), reservation.request().getId()));
    }

    @Test
    void failedPaymentCanBeRetriedAndCreatesOnlyOneConfirmationPerRecipient() {
        Reservation reservation = createReservation();

        Payment failedPayment = pay(reservation, "rechazado@nester.test");

        assertEquals(Payment.Status.FALLIDO, failedPayment.getStatus());
        assertEquals(
                RentalRequest.Status.PENDIENTE_PAGO,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                0L,
                countConfirmations(reservation.owner(), reservation.request().getId()));
        assertEquals(
                0L,
                countConfirmations(reservation.tenant(), reservation.request().getId()));

        Payment retriedPayment = pay(reservation, "aprobado@nester.test");

        assertEquals(failedPayment.getId(), retriedPayment.getId());
        assertEquals(Payment.Status.COMPLETADO, retriedPayment.getStatus());
        assertEquals(
                RentalRequest.Status.CONFIRMADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                1L,
                countConfirmations(reservation.owner(), reservation.request().getId()));
        assertEquals(
                1L,
                countConfirmations(reservation.tenant(), reservation.request().getId()));
    }

    private Reservation createReservation() {
        User tenant = userRepository.save(new User(
                "Inquilina",
                "Prueba",
                "tenant@example.test",
                "600000001",
                "hash",
                User.UserRole.INQUILINO));
        User owner = userRepository.save(new User(
                "Propietario",
                "Prueba",
                "owner@example.test",
                "600000002",
                "hash",
                User.UserRole.PROPIETARIO));

        Property property = propertyRepository.save(new Property(
                "Piso de prueba",
                "España",
                "Madrid",
                "28001",
                "Calle de prueba 1",
                Property.PropertyType.PISO,
                2,
                2,
                1,
                2,
                Set.of(),
                "Descripción de prueba",
                new BigDecimal("50.00"),
                owner,
                Property.BookingMode.REQUEST));

        RentalRequest request = new RentalRequest(
                property,
                tenant,
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(12),
                1,
                new BigDecimal("100.00"));
        request.startPaymentPeriod();

        return new Reservation(
                tenant,
                owner,
                rentalRequestRepository.save(request));
    }

    private Payment pay(Reservation reservation, String paypalEmail) {
        return paymentService.pay(
                reservation.request().getId(),
                reservation.tenant(),
                Payment.Method.PAYPAL,
                null,
                null,
                null,
                null,
                paypalEmail);
    }

    private long countConfirmations(User recipient, Long requestId) {
        return userNotificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(recipient.getId())
                .stream()
                .filter(notification -> notification.getRentalRequest().getId().equals(requestId))
                .filter(notification -> notification.getType()
                        == UserNotification.Type.RESERVA_CONFIRMADA)
                .count();
    }

    private record Reservation(
            User tenant,
            User owner,
            RentalRequest request) {
    }
}
