package es.uclm.Nester.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PaymentTest {

    @Test
    void shouldCompletePendingPayment() {
        Payment payment = payment();

        payment.complete();

        assertEquals(Payment.Status.COMPLETADO, payment.getStatus());
    }

    @Test
    void shouldFailPendingPaymentAndAllowRetry() {
        Payment payment = payment();

        payment.fail();
        assertEquals(Payment.Status.FALLIDO, payment.getStatus());

        payment.startRetry(Payment.Method.PAYPAL);

        assertEquals(Payment.Status.PENDIENTE, payment.getStatus());
        assertEquals(Payment.Method.PAYPAL, payment.getMethod());
    }

    @Test
    void shouldRefundCompletedPayment() {
        Payment payment = payment();
        payment.complete();

        payment.refund();

        assertEquals(Payment.Status.REEMBOLSADO, payment.getStatus());
    }

    @Test
    void shouldRejectRetryFromRefundedPayment() {
        Payment payment = payment();
        payment.complete();
        payment.refund();

        assertThrows(
                IllegalStateException.class,
                () -> payment.startRetry(Payment.Method.PAYPAL));
    }

    @Test
    void shouldRejectCompletingOrFailingNonPendingPayment() {
        Payment payment = payment();
        payment.fail();

        assertThrows(IllegalStateException.class, payment::complete);

        payment.startRetry(Payment.Method.PAYPAL);
        payment.complete();

        assertThrows(IllegalStateException.class, payment::fail);
    }

    @Test
    void shouldRejectRefundingNonCompletedPayment() {
        Payment payment = payment();

        assertThrows(IllegalStateException.class, payment::refund);
    }

    private static Payment payment() {
        User tenant = new User(
                "Inquilina", "Prueba", "tenant@example.test",
                "600000001", "hash", User.UserRole.INQUILINO);

        User owner = new User(
                "Propietario", "Prueba", "owner@example.test",
                "600000002", "hash", User.UserRole.PROPIETARIO);

        Property property = new Property(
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
                Property.BookingMode.REQUEST);

        RentalRequest request = new RentalRequest(
                property,
                tenant,
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(12),
                1,
                new BigDecimal("100.00"));

        return new Payment(request, Payment.Method.TARJETA_CREDITO);
    }
}
