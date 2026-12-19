package es.uclm.Nester.service;

import java.time.YearMonth;
import java.util.Locale;

import org.springframework.stereotype.Service;

import es.uclm.Nester.domain.Payment.Method;
import es.uclm.Nester.domain.Payment.SimulatedResult;

@Service
public class SimulatedPaymentGateway {

    private static final String APPROVED_TEST_CARD = "0000000000000001";
    private static final String DECLINED_TEST_CARD = "0000000000000002";
    private static final String APPROVED_PAYPAL_EMAIL = "aprobado@nester.test";
    private static final String DECLINED_PAYPAL_EMAIL = "rechazado@nester.test";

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
                "Usa uno de los números de tarjeta ficticios indicados en el formulario.");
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
                "Usa uno de los correos PayPal ficticios indicados en el formulario.");
    }

    private void validateCardDetails(
            String cardholder,
            String cardNumber,
            String cardExpiry,
            String cardSecurityCode) {
        if (cardholder == null || cardholder.isBlank()) {
            throw new PaymentDataValidationException(
                    "Introduce el nombre ficticio del titular de la tarjeta.");
        }

        String normalizedCardNumber = cardNumber == null
                ? ""
                : cardNumber.replaceAll("\\s", "");
        if (!normalizedCardNumber.matches("\\d{16}")) {
            throw new PaymentDataValidationException(
                    "El número de tarjeta de prueba debe tener 16 dígitos.");
        }

        if (cardExpiry == null || cardExpiry.isBlank()) {
            throw new PaymentDataValidationException(
                    "Introduce la fecha de caducidad de prueba.");
        }

        if (!cardExpiry.matches("(0[1-9]|1[0-2])/[0-9]{2}")) {
            throw new PaymentDataValidationException(
                    "La fecha de caducidad debe tener el formato MM/AA, por ejemplo 08/28.");
        }

        int month = Integer.parseInt(cardExpiry.substring(0, 2));
        int year = 2000 + Integer.parseInt(cardExpiry.substring(3, 5));
        YearMonth expiry = YearMonth.of(year, month);
        if (expiry.isBefore(YearMonth.now())) {
            throw new PaymentDataValidationException(
                    "La fecha de caducidad de prueba debe ser actual o futura.");
        }

        if (cardSecurityCode == null
                || !cardSecurityCode.matches("\\d{3}")) {
            throw new PaymentDataValidationException(
                    "El código de seguridad de prueba debe tener tres dígitos.");
        }
    }
}
