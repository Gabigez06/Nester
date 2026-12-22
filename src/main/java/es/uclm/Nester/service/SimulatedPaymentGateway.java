package es.uclm.nester.service;

import java.time.YearMonth;
import java.util.Locale;

import org.springframework.stereotype.Service;

import es.uclm.nester.domain.Payment.Method;
import es.uclm.nester.domain.Payment.SimulatedResult;

@Service
public class SimulatedPaymentGateway {

    private static final String APPROVED_TEST_CARD = "0000000000000001";
    private static final String DECLINED_TEST_CARD = "0000000000000002";
    private static final String APPROVED_PAYPAL_EMAIL = "aprobado@nester.test";
    private static final String DECLINED_PAYPAL_EMAIL = "rechazado@nester.test";
    private static final int EXPIRY_YEAR_BASE = 2000;

    public SimulatedResult process(
            Method method,
            String cardholder,
            String cardNumber,
            String cardExpiry,
            String cardSecurityCode,
            String paypalEmail) {
        if (method == null) {
            throw new PaymentDataValidationException("Selecciona un método de pago.");
        }

        if (method == Method.PAYPAL) {
            return processPayPal(paypalEmail);
        }

        validateCardDetails(cardholder, cardNumber, cardExpiry, cardSecurityCode);
        String normalizedCardNumber = cardNumber.replaceAll("\\s", "");
        if (APPROVED_TEST_CARD.equals(normalizedCardNumber)) {
            return SimulatedResult.APROBADO;
        }
        if (DECLINED_TEST_CARD.equals(normalizedCardNumber)) {
            return SimulatedResult.FALLIDO;
        }

        throw new PaymentDataValidationException(
                "No se ha podido validar la tarjeta. Revisa los datos e inténtalo de nuevo.");
    }

    private SimulatedResult processPayPal(String paypalEmail) {
        String normalizedEmail = paypalEmail == null
                ? ""
                : paypalEmail.trim().toLowerCase(Locale.ROOT);

        if (APPROVED_PAYPAL_EMAIL.equals(normalizedEmail)) {
            return SimulatedResult.APROBADO;
        }
        if (DECLINED_PAYPAL_EMAIL.equals(normalizedEmail)) {
            return SimulatedResult.FALLIDO;
        }

        throw new PaymentDataValidationException(
                "No se ha podido validar la cuenta de PayPal. Revisa el correo e inténtalo de nuevo.");
    }

    private void validateCardDetails(
            String cardholder,
            String cardNumber,
            String cardExpiry,
            String cardSecurityCode) {
        if (cardholder == null || cardholder.isBlank()) {
            throw new PaymentDataValidationException(
                    "Introduce el nombre del titular de la tarjeta.");
        }

        String normalizedCardNumber = cardNumber == null
                ? ""
                : cardNumber.replaceAll("\\s", "");
        if (!normalizedCardNumber.matches("\\d{16}")) {
            throw new PaymentDataValidationException(
                    "El número de tarjeta debe tener 16 dígitos.");
        }

        if (cardExpiry == null || cardExpiry.isBlank()) {
            throw new PaymentDataValidationException(
                    "Introduce la fecha de caducidad de la tarjeta.");
        }

        if (!cardExpiry.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw new PaymentDataValidationException(
                    "La fecha de caducidad debe tener el formato MM/AA, por ejemplo 08/28.");
        }

        String[] expiration = cardExpiry.split("/");
        int month = Integer.parseInt(expiration[0]);
        int year = EXPIRY_YEAR_BASE + Integer.parseInt(expiration[1]);
        YearMonth expiry = YearMonth.of(year, month);
        if (expiry.isBefore(YearMonth.now())) {
            throw new PaymentDataValidationException(
                    "La fecha de caducidad debe ser actual o futura.");
        }

        if (cardSecurityCode == null
                || !cardSecurityCode.matches("\\d{3}")) {
            throw new PaymentDataValidationException(
                    "El código de seguridad debe tener tres dígitos.");
        }
    }
}
