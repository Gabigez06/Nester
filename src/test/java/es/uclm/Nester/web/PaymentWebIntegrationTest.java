package es.uclm.nester.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.repository.UserRepository;
import es.uclm.nester.service.PaymentService;
import es.uclm.nester.service.PaymentService.PaymentDetails;
import es.uclm.nester.service.RentalRequestService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PaymentWebIntegrationTest {

    private static final String PAYMENT_URL = "/pagos/{requestId}";
    private static final String APPROVED_PAYPAL = "aprobado@nester.test";
    private static final String APPROVED_CARD = "0000 0000 0000 0001";
    private static final String DECLINED_CARD = "0000 0000 0000 0002";
    private static final String COUNTDOWN_ATTRIBUTE = "tiempoRestantePorSolicitud";
    private static final DateTimeFormatter EXPIRY_FORMAT = DateTimeFormatter.ofPattern("MM/uu", Locale.ROOT);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PropertyRepository properties;

    @Autowired
    private UserRepository users;

    @Autowired
    private PaymentRepository payments;

    @Autowired
    private RentalRequestRepository requests;

    @Autowired
    private RentalRequestService rentals;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void declinedCreditCardCanBeRetriedWithDebitCardOnTheSameReservation() throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        MockHttpSession tenantSession = sessionFor(booking.tenant());

        mvc.perform(get("/inquilino/reservas").session(tenantSession))
                .andExpect(status().isOk())
                .andExpect(model().attribute(COUNTDOWN_ATTRIBUTE, hasEntry(is(requestId), greaterThan(0L))));

        mvc.perform(cardPayment(requestId, tenantSession, Payment.Method.TARJETA_CREDITO, DECLINED_CARD, "123"))
                .andExpect(status().isOk())
                .andExpect(view().name("pago"))
                .andExpect(content().string(containsString("No se ha podido completar el pago")))
                .andExpect(model().attribute("form", hasProperty("method", is("TARJETA_CREDITO"))));

        Payment declined = payments.findByRentalRequestId(requestId).orElseThrow();
        Long paymentId = declined.getId();
        assertThat(declined.getStatus()).isEqualTo(Payment.Status.FALLIDO);
        assertThat(declined.getMethod()).isEqualTo(Payment.Method.TARJETA_CREDITO);
        assertThat(currentStatus(requestId)).isEqualTo(RentalRequest.Status.PENDIENTE_PAGO);

        mvc.perform(cardPayment(requestId, tenantSession, Payment.Method.TARJETA_DEBITO, APPROVED_CARD, "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notificaciones"))
                .andExpect(flash().attribute("success", "Pago completado. Tu reserva está confirmada."));

        entityManager.flush();
        entityManager.clear();
        Payment confirmed = payments.findByRentalRequestId(requestId).orElseThrow();
        assertThat(confirmed.getId()).isEqualTo(paymentId);
        assertThat(confirmed.getStatus()).isEqualTo(Payment.Status.COMPLETADO);
        assertThat(confirmed.getMethod()).isEqualTo(Payment.Method.TARJETA_DEBITO);
        assertThat(confirmed.getAmount()).isEqualByComparingTo("85.00");
        assertThat(currentStatus(requestId)).isEqualTo(RentalRequest.Status.CONFIRMADA);

        mvc.perform(get(PAYMENT_URL, requestId).session(tenantSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Esta solicitud ya está pagada y la reserva está confirmada.")))
                .andExpect(content().string(not(containsString(">Pagar</button>"))));
        mvc.perform(get("/inquilino/reservas").session(tenantSession))
                .andExpect(status().isOk())
                .andExpect(model().attribute(COUNTDOWN_ATTRIBUTE, not(hasKey(requestId))));

        mvc.perform(paypalPayment(requestId, tenantSession, APPROVED_PAYPAL))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pagos/" + requestId))
                .andExpect(flash().attribute("error", "Esta solicitud ya está pagada."));
        assertThat(payments.findByRentalRequestId(requestId).orElseThrow().getId()).isEqualTo(paymentId);
    }

    @Test
    void approvedCardLeavesAnOwnerApprovalRequestPaidAndPreventsASecondPayment() throws Exception {
        Booking booking = book(Property.BookingMode.REQUEST);
        Long requestId = booking.request().getId();
        MockHttpSession tenantSession = sessionFor(booking.tenant());

        mvc.perform(cardPayment(requestId, tenantSession, Payment.Method.TARJETA_CREDITO, APPROVED_CARD, "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notificaciones"))
                .andExpect(flash().attribute("success", containsString("pendiente de aprobación por el propietario")));

        Payment payment = payments.findByRentalRequestId(requestId).orElseThrow();
        assertThat(payment.getStatus()).isEqualTo(Payment.Status.COMPLETADO);
        assertThat(currentStatus(requestId)).isEqualTo(RentalRequest.Status.SOLICITADA);

        mvc.perform(get(PAYMENT_URL, requestId).session(tenantSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("pendiente de la decisión del propietario")))
                .andExpect(content().string(not(containsString(">Pagar</button>"))));
        mvc.perform(paypalPayment(requestId, tenantSession, APPROVED_PAYPAL))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pagos/" + requestId))
                .andExpect(flash().attribute("error", "Esta solicitud ya está pagada."));
        assertThat(payments.findByRentalRequestId(requestId).orElseThrow().getId()).isEqualTo(payment.getId());
    }

    @Test
    void invalidCardDataRedisplaysTheFormAndDoesNotSaveAPayment() throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();

        mvc.perform(cardPayment(requestId, sessionFor(booking.tenant()), Payment.Method.TARJETA_CREDITO,
                        APPROVED_CARD, "12"))
                .andExpect(status().isOk())
                .andExpect(view().name("pago"))
                .andExpect(content().string(containsString("El código de seguridad debe tener tres dígitos.")))
                .andExpect(model().attribute("form", hasProperty("method", is("TARJETA_CREDITO"))));

        assertNoPayment(requestId);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "no-admitida@example.test")
    void unsupportedOrMissingPaypalEmailLeavesTheReservationPayable(String email) throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();

        mvc.perform(paypalPayment(requestId, sessionFor(booking.tenant()), email))
                .andExpect(status().isOk())
                .andExpect(view().name("pago"))
                .andExpect(content().string(containsString("No se ha podido validar la cuenta de PayPal")))
                .andExpect(content().string(containsString(">Pagar</button>")));

        assertNoPayment(requestId);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "TRANSFERENCIA")
    void unsupportedOrMissingMethodPromptsTheTenantToChooseOne(String method) throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        MockHttpServletRequestBuilder submission = paymentPost(requestId, sessionFor(booking.tenant()));
        if (method != null) {
            submission.param("method", method);
        }

        mvc.perform(submission)
                .andExpect(status().isOk())
                .andExpect(view().name("pago"))
                .andExpect(content().string(containsString("Selecciona un método de pago.")));

        assertNoPayment(requestId);
    }

    @Test
    void anotherTenantCannotOpenOrPayTheReservation() throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        User other = users.save(new User("Otra", "Persona", "other-payment@example.test", "600000003",
                "hash", User.UserRole.INQUILINO));
        MockHttpSession otherSession = sessionFor(other);

        mvc.perform(get(PAYMENT_URL, requestId).session(otherSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notificaciones"))
                .andExpect(flash().attribute("error", "Esta solicitud no pertenece a tu cuenta."));
        mvc.perform(paypalPayment(requestId, otherSession, APPROVED_PAYPAL))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pagos/" + requestId))
                .andExpect(flash().attribute("error", "Esta solicitud no pertenece a tu cuenta."));
        mvc.perform(paymentPost(requestId, otherSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notificaciones"))
                .andExpect(flash().attribute("error", "Esta solicitud no pertenece a tu cuenta."));

        assertNoPayment(requestId);
    }

    @Test
    void visitorsAndOwnersAreRedirectedToLoginForTenantPayments() throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        MockHttpSession ownerSession = sessionFor(booking.owner());

        mvc.perform(get(PAYMENT_URL, requestId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get(PAYMENT_URL, requestId).session(ownerSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mvc.perform(paypalPayment(requestId, ownerSession, APPROVED_PAYPAL))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertNoPayment(requestId);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void missingOrExpiredDeadlinePreventsPayment(boolean missingDeadline) throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        LocalDateTime deadline = missingDeadline ? null : LocalDateTime.now().minusMinutes(5);
        ReflectionTestUtils.setField(booking.request(), "paymentDeadline", deadline);
        entityManager.flush();
        entityManager.clear();
        MockHttpSession tenantSession = sessionFor(booking.tenant());

        mvc.perform(get(PAYMENT_URL, requestId).session(tenantSession))
                .andExpect(status().isOk())
                .andExpect(view().name("pago"))
                .andExpect(model().attribute("plazoPagoVencido", true))
                .andExpect(content().string(containsString("El plazo para pagar ha vencido")))
                .andExpect(content().string(not(containsString(">Pagar</button>"))));

        var countdown = mvc.perform(get("/inquilino/reservas").session(tenantSession))
                .andExpect(status().isOk());
        if (missingDeadline) {
            countdown.andExpect(model().attribute(COUNTDOWN_ATTRIBUTE, not(hasKey(requestId))));
        } else {
            countdown.andExpect(model().attribute(COUNTDOWN_ATTRIBUTE, hasEntry(requestId, 0L)));
        }

        mvc.perform(paypalPayment(requestId, tenantSession, APPROVED_PAYPAL))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pagos/" + requestId))
                .andExpect(flash().attribute("error", "El plazo de tres días para pagar esta solicitud ha vencido."));

        assertNoPayment(requestId);
    }

    @Test
    void canceledAndUnknownReservationsCannotBePaid() throws Exception {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        rentals.cancelRental(requestId, booking.tenant());
        MockHttpSession tenantSession = sessionFor(booking.tenant());

        mvc.perform(get(PAYMENT_URL, requestId).session(tenantSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notificaciones"))
                .andExpect(flash().attribute("error", "Esta solicitud no admite pagos."));
        mvc.perform(paypalPayment(requestId, tenantSession, APPROVED_PAYPAL))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pagos/" + requestId))
                .andExpect(flash().attribute("error", "Esta solicitud no admite pagos."));
        mvc.perform(get(PAYMENT_URL, Long.MAX_VALUE).session(tenantSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notificaciones"))
                .andExpect(flash().attribute("error", "No se ha encontrado la solicitud."));

        assertThat(payments.findByRentalRequestId(requestId)).isEmpty();
        assertThat(currentStatus(requestId)).isEqualTo(RentalRequest.Status.CANCELADA);
    }

    @Test
    void paymentServiceValidatesTheTenantAndMethodIndependentlyOfTheForm() {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        User tenant = booking.tenant();
        User owner = booking.owner();
        PaymentDetails validDetails = new PaymentDetails(Payment.Method.PAYPAL, null, null, null, null, APPROVED_PAYPAL);
        PaymentDetails missingMethod = new PaymentDetails(null, null, null, null, null, APPROVED_PAYPAL);

        assertThatThrownBy(() -> paymentService.pay(requestId, tenant, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selecciona un método de pago.");
        assertThatThrownBy(() -> paymentService.pay(requestId, tenant, missingMethod))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selecciona un método de pago.");
        assertThatThrownBy(() -> paymentService.pay(requestId, null, validDetails))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Solo un inquilino puede realizar este pago.");
        assertThatThrownBy(() -> paymentService.pay(requestId, owner, validDetails))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Solo un inquilino puede realizar este pago.");

        assertNoPayment(requestId);
    }

    @Test
    void inconsistentPreviouslyCompletedPaymentIsNotChargedAgain() {
        Booking booking = book(Property.BookingMode.DIRECT);
        Long requestId = booking.request().getId();
        User tenant = booking.tenant();
        Payment original = new Payment(booking.request(), Payment.Method.PAYPAL);
        original.complete();
        Long originalId = payments.saveAndFlush(original).getId();
        PaymentDetails retry = new PaymentDetails(Payment.Method.PAYPAL, null, null, null, null, APPROVED_PAYPAL);

        assertThatThrownBy(() -> paymentService.pay(requestId, tenant, retry))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Esta solicitud ya está pagada.");

        Payment stored = payments.findByRentalRequestId(requestId).orElseThrow();
        assertThat(stored.getId()).isEqualTo(originalId);
        assertThat(stored.getStatus()).isEqualTo(Payment.Status.COMPLETADO);
    }

    @Test
    void paymentDetailsLeaveTestCredentialsOutOfTheirTextRepresentation() {
        PaymentDetails details = new PaymentDetails(Payment.Method.TARJETA_CREDITO, "Titular de pruebas",
                APPROVED_CARD, "12/99", "123", APPROVED_PAYPAL);

        assertThat(details.toString()).contains("PaymentDetails")
                .doesNotContain(APPROVED_CARD, "Titular de pruebas", "12/99", "123", APPROVED_PAYPAL);
    }

    private Booking book(Property.BookingMode mode) {
        User tenant = users.save(new User("Inquilina", "Prueba", "payment-tenant@example.test", "600000001",
                "hash", User.UserRole.INQUILINO));
        User owner = users.save(new User("Propietario", "Prueba", "payment-owner@example.test", "600000002",
                "hash", User.UserRole.PROPIETARIO));
        Property property = properties.save(new Property(
                new Property.Details("Piso de prueba de pago", new Property.Location("España", "Madrid", "28001",
                        "Calle de prueba 1"), Property.PropertyType.PISO, new Property.Layout(2, 2, 1, 2),
                        Set.of(), "Inmueble de pruebas"),
                new Property.Offer(new BigDecimal("85.00"), mode, Property.PoliticaCancelacion.REEMBOLSABLE),
                owner));
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(1);
        RentalRequest request = mode == Property.BookingMode.DIRECT
                ? rentals.reserveImmediately(property.getId(), null, tenant, checkIn, checkOut, 1)
                : rentals.requestRental(property.getId(), null, tenant, checkIn, checkOut, 1);
        return new Booking(tenant, owner, request);
    }

    private static MockHttpSession sessionFor(User user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("usuarioLogueado", AuthenticatedUserSession.from(user));
        return session;
    }

    private MockHttpServletRequestBuilder paymentPost(Long requestId, MockHttpSession session) throws Exception {
        var page = mvc.perform(get("/").session(session)).andExpect(status().isOk()).andReturn();
        CsrfToken token = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
        return post(PAYMENT_URL, requestId).session(session).param(token.getParameterName(), token.getToken());
    }

    private MockHttpServletRequestBuilder cardPayment(Long requestId, MockHttpSession session, Payment.Method method,
            String number, String securityCode) throws Exception {
        return paymentPost(requestId, session)
                .param("method", method.name())
                .param("cardholder", "Titular de pruebas")
                .param("cardNumber", number)
                .param("cardExpiry", YearMonth.now().plusMonths(2).format(EXPIRY_FORMAT))
                .param("cardSecurityCode", securityCode);
    }

    private MockHttpServletRequestBuilder paypalPayment(Long requestId, MockHttpSession session, String email)
            throws Exception {
        MockHttpServletRequestBuilder submission = paymentPost(requestId, session).param("method", "PAYPAL");
        return email == null ? submission : submission.param("paypalEmail", email);
    }

    private RentalRequest.Status currentStatus(Long requestId) {
        return requests.findById(requestId).orElseThrow().getStatus();
    }

    private void assertNoPayment(Long requestId) {
        assertThat(payments.findByRentalRequestId(requestId)).isEmpty();
        assertThat(currentStatus(requestId)).isEqualTo(RentalRequest.Status.PENDIENTE_PAGO);
    }

    private record Booking(User tenant, User owner, RentalRequest request) {
    }
}
