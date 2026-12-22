package es.uclm.nester.service;

/** Indicates that submitted simulated payment details are invalid. */
public class PaymentDataValidationException extends IllegalArgumentException {

    public PaymentDataValidationException(String message) {
        super(message);
    }
}
