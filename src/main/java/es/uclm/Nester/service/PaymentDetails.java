package es.uclm.nester.service;

import es.uclm.nester.domain.Payment.Method;

public record PaymentDetails(
        Method method,
        String cardholder,
        String cardNumber,
        String cardExpiry,
        String cardSecurityCode,
        String paypalEmail) {
}
