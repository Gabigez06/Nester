package es.uclm.Nester.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    private RentalRequestService rentalRequestService;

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
    void approvedPaymentLeavesRequestPendingDecisionAndNotifiesOwner() {
        Reservation reservation = createReservation(Property.BookingMode.REQUEST);

        Payment payment = pay(reservation, "aprobado@nester.test");

        assertEquals(Payment.Status.COMPLETADO, payment.getStatus());
        RentalRequest updated = rentalRequestRepository.findById(reservation.request().getId())
                .orElseThrow();
        assertEquals(RentalRequest.Status.SOLICITADA, updated.getStatus());
        assertEquals(
                1L,
                countNotifications(reservation.owner(), reservation.request().getId(),
                        UserNotification.Type.SOLICITUD_RECIBIDA));
        assertEquals(
                0L,
                countNotifications(reservation.tenant(), reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
    }

    @Test
    void failedPaymentCanBeRetriedWithoutDuplicatingRequest() {
        Reservation reservation = createReservation(Property.BookingMode.REQUEST);

        Payment failedPayment = pay(reservation, "rechazado@nester.test");

        assertEquals(Payment.Status.FALLIDO, failedPayment.getStatus());
        assertEquals(
                RentalRequest.Status.PENDIENTE_PAGO,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(1L, rentalRequestRepository.count());

        Payment retriedPayment = pay(reservation, "aprobado@nester.test");

        assertEquals(failedPayment.getId(), retriedPayment.getId());
        assertEquals(Payment.Status.COMPLETADO, retriedPayment.getStatus());
        assertEquals(1L, rentalRequestRepository.count());
        assertEquals(
                RentalRequest.Status.SOLICITADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
    }

    @Test
    void approvePaidRequestConfirmsWithoutSecondPaymentAndNotifiesTenant() {
        Reservation reservation = createReservation(Property.BookingMode.REQUEST);
        pay(reservation, "aprobado@nester.test");

        rentalRequestService.approveRental(reservation.request().getId(), reservation.owner());

        assertEquals(
                RentalRequest.Status.CONFIRMADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(1L, paymentRepository.count());
        assertEquals(
                1L,
                countNotifications(reservation.tenant(), reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
    }

    @Test
    void rejectPaidRequestRefundsOnceAndNotifiesTenant() {
        Reservation reservation = createReservation(Property.BookingMode.REQUEST);
        pay(reservation, "aprobado@nester.test");

        rentalRequestService.rejectRental(reservation.request().getId(), reservation.owner());

        assertEquals(
                RentalRequest.Status.RECHAZADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        Payment payment = paymentRepository.findByRentalRequestId(reservation.request().getId())
                .orElseThrow();
        assertEquals(Payment.Status.REEMBOLSADO, payment.getStatus());
        assertEquals(
                1L,
                countNotifications(reservation.tenant(), reservation.request().getId(),
                        UserNotification.Type.SOLICITUD_RECHAZADA));
        assertEquals(
                1L,
                countNotifications(reservation.tenant(), reservation.request().getId(),
                        UserNotification.Type.REEMBOLSO_REALIZADO));

        assertThrows(
                IllegalArgumentException.class,
                () -> rentalRequestService.rejectRental(
                        reservation.request().getId(), reservation.owner()));

        Payment afterSecondReject =
                paymentRepository.findByRentalRequestId(reservation.request().getId())
                        .orElseThrow();
        assertEquals(Payment.Status.REEMBOLSADO, afterSecondReject.getStatus());
        assertEquals(
                1L,
                countNotifications(reservation.tenant(), reservation.request().getId(),
                        UserNotification.Type.REEMBOLSO_REALIZADO));
    }

    @Test
    void directReservationApprovedPaymentConfirmsAndNotifiesEachRecipientOnce() {
        Reservation reservation = createReservation(Property.BookingMode.DIRECT);

        Payment payment = pay(reservation, "aprobado@nester.test");

        assertEquals(Payment.Status.COMPLETADO, payment.getStatus());
        assertEquals(
                RentalRequest.Status.CONFIRMADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                1L,
                countNotifications(reservation.owner(), reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
        assertEquals(
                1L,
                countNotifications(reservation.tenant(), reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
    }

    private Reservation createReservation(Property.BookingMode bookingMode) {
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
                bookingMode));

        LocalDate checkIn = LocalDate.now().plusDays(10);
        RentalRequest request = rentalRequestService.requestRental(
                property.getId(),
                null,
                tenant,
                checkIn,
                checkIn.plusDays(2),
                1);

        return new Reservation(tenant, owner, request);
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

    private long countNotifications(
            User recipient,
            Long requestId,
            UserNotification.Type type) {
        return userNotificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(recipient.getId())
                .stream()
                .filter(notification -> notification.getRentalRequest().getId().equals(requestId))
                .filter(notification -> notification.getType() == type)
                .count();
    }

    private record Reservation(
            User tenant,
            User owner,
            RentalRequest request) {
    }
}