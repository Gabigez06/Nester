package es.uclm.nester.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.nester.domain.Payment.Method;
import es.uclm.nester.domain.Payment.SimulatedResult;

class SimulatedPaymentGatewayTest {

    private static final String TEST_CARDHOLDER = "Titular de pruebas";
    private static final String TEST_CARD = "0000000000000001";
    private static final String TEST_SECURITY_CODE = "123";
    private static final DateTimeFormatter EXPIRY_FORMAT = DateTimeFormatter.ofPattern("MM/uu", Locale.ROOT);

    private final SimulatedPaymentGateway gateway = new SimulatedPaymentGateway();

    @Test
    void paymentRequiresAnExplicitMethod() {
        assertThatThrownBy(() -> gateway.process(null, null, null, null, null, null))
                .isInstanceOf(PaymentDataValidationException.class)
                .hasMessage("Selecciona un método de pago.");
    }

    @ParameterizedTest
    @CsvSource({
        "TARJETA_CREDITO, 0000 0000 0000 0001, APROBADO",
        "TARJETA_DEBITO, 0000000000000002, FALLIDO"
    })
    void simulatedCardsReturnTheirConfiguredOutcome(Method method, String number, SimulatedResult expected) {
        SimulatedResult result = gateway.process(
                method, TEST_CARDHOLDER, number, futureExpiry(), TEST_SECURITY_CODE, null);

        assertThat(result).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCards")
    void rejectsInvalidCardData(String scenario, String cardholder, String number, String expiry,
            String securityCode, String expectedMessage) {
        assertThatThrownBy(() -> gateway.process(Method.TARJETA_CREDITO, cardholder, number, expiry,
                securityCode, null))
                .as(scenario)
                .isInstanceOf(PaymentDataValidationException.class)
                .hasMessageContaining(expectedMessage);
    }

    static Stream<Arguments> invalidCards() {
        String expiry = futureExpiry();
        return Stream.of(
                arguments("titular ausente", null, TEST_CARD, expiry, TEST_SECURITY_CODE, "nombre del titular"),
                arguments("titular en blanco", " ", TEST_CARD, expiry, TEST_SECURITY_CODE, "nombre del titular"),
                arguments("tarjeta ausente", TEST_CARDHOLDER, null, expiry, TEST_SECURITY_CODE, "16 dígitos"),
                arguments("tarjeta con letras", TEST_CARDHOLDER, "000000000000000X", expiry, TEST_SECURITY_CODE,
                        "16 dígitos"),
                arguments("caducidad ausente", TEST_CARDHOLDER, TEST_CARD, null, TEST_SECURITY_CODE,
                        "Introduce la fecha"),
                arguments("caducidad en blanco", TEST_CARDHOLDER, TEST_CARD, " ", TEST_SECURITY_CODE,
                        "Introduce la fecha"),
                arguments("mes imposible", TEST_CARDHOLDER, TEST_CARD, "13/28", TEST_SECURITY_CODE, "formato MM/AA"),
                arguments("caducidad en el pasado", TEST_CARDHOLDER, TEST_CARD, "01/00", TEST_SECURITY_CODE,
                        "actual o futura"),
                arguments("CVV ausente", TEST_CARDHOLDER, TEST_CARD, expiry, null, "tres dígitos"),
                arguments("CVV con cuatro dígitos", TEST_CARDHOLDER, TEST_CARD, expiry, "1234", "tres dígitos"),
                arguments("tarjeta ajena al simulador", TEST_CARDHOLDER, "0000000000000003", expiry,
                        TEST_SECURITY_CODE, "No se ha podido validar la tarjeta"));
    }

    @ParameterizedTest
    @CsvSource({
        "' ApRoBaDo@NeStEr.TeSt ', APROBADO",
        "' RECHAZADO@NESTER.TEST ', FALLIDO"
    })
    void paypalMatchesTestAccountsAfterNormalizingTheEmail(String email, SimulatedResult expected) {
        assertThat(gateway.process(Method.PAYPAL, null, null, null, null, email)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "no-admitida@example.test")
    void rejectsMissingOrUnsupportedPaypalAccounts(String email) {
        assertThatThrownBy(() -> gateway.process(Method.PAYPAL, null, null, null, null, email))
                .isInstanceOf(PaymentDataValidationException.class)
                .hasMessageContaining("No se ha podido validar la cuenta de PayPal");
    }

    private static String futureExpiry() {
        return YearMonth.now().plusMonths(2).format(EXPIRY_FORMAT);
    }
}
