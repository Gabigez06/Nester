package es.uclm.nester.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.Property.PoliticaCancelacion;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.UserNotification;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.repository.UserNotificationRepository;
import es.uclm.nester.repository.UserRepository;
import es.uclm.nester.service.WishlistService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PaymentServiceIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RentalRequestService rentalRequestService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MockMvc mvc;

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

    @Autowired
    private WishlistService wishlistService;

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
                countNotifications(
                        reservation.owner(),
                        reservation.request().getId(),
                        UserNotification.Type.SOLICITUD_RECIBIDA));
        assertEquals(
                0L,
                countNotifications(
                        reservation.tenant(),
                        reservation.request().getId(),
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

        rentalRequestService.approveRental(
                reservation.request().getId(),
                reservation.owner());

        assertEquals(
                RentalRequest.Status.CONFIRMADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(1L, paymentRepository.count());
        assertEquals(
                1L,
                countNotifications(
                        reservation.tenant(),
                        reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
    }

    @Test
    void rejectPaidRequestRefundsOnceAndNotifiesTenant() {
        Reservation reservation = createReservation(Property.BookingMode.REQUEST);
        pay(reservation, "aprobado@nester.test");

        rentalRequestService.rejectRental(
                reservation.request().getId(),
                reservation.owner());

        assertEquals(
                RentalRequest.Status.RECHAZADA,
                rentalRequestRepository.findById(reservation.request().getId())
                        .orElseThrow()
                        .getStatus());

        Payment payment = paymentRepository
                .findByRentalRequestId(reservation.request().getId())
                .orElseThrow();
        assertEquals(Payment.Status.REEMBOLSADO, payment.getStatus());
        assertEquals(
                1L,
                countNotifications(
                        reservation.tenant(),
                        reservation.request().getId(),
                        UserNotification.Type.SOLICITUD_RECHAZADA));
        assertEquals(
                1L,
                countNotifications(
                        reservation.tenant(),
                        reservation.request().getId(),
                        UserNotification.Type.REEMBOLSO_REALIZADO));

        Long requestId = reservation.request().getId();
        User owner = reservation.owner();
        assertThrows(
                IllegalArgumentException.class,
                () -> rentalRequestService.rejectRental(requestId, owner));

        Payment afterSecondReject = paymentRepository
                .findByRentalRequestId(reservation.request().getId())
                .orElseThrow();
        assertEquals(Payment.Status.REEMBOLSADO, afterSecondReject.getStatus());
        assertEquals(
                1L,
                countNotifications(
                        reservation.tenant(),
                        reservation.request().getId(),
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
                countNotifications(
                        reservation.owner(),
                        reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
        assertEquals(
                1L,
                countNotifications(
                        reservation.tenant(),
                        reservation.request().getId(),
                        UserNotification.Type.RESERVA_CONFIRMADA));
    }

    @ParameterizedTest
    @CsvSource({
        "REEMBOLSABLE, 100.01",
        "REEMBOLSABLE_50_PER, 50.01",
        "NO_REEMBOLSABLE, 0.00",
        "REEMBOLSABLE_90_PER, 90.01"
    })
    void cancellationAppliesAndRecordsTheAnnouncedRefund(
            PoliticaCancelacion policy,
            BigDecimal expectedRefund) {
        BigDecimal originalAmount = new BigDecimal("100.01");
        Reservation reservation = createReservation(policy, originalAmount);
        Long requestId = reservation.request().getId();
        pay(reservation, "aprobado@nester.test");

        rentalRequestService.cancelRental(requestId, reservation.tenant());
        entityManager.flush();
        entityManager.clear();

        RentalRequest cancelled = rentalRequestRepository.findById(requestId).orElseThrow();
        Payment payment = paymentRepository.findByRentalRequestId(requestId).orElseThrow();
        boolean shouldRefund = expectedRefund.signum() > 0;

        assertEquals(RentalRequest.Status.CANCELADA, cancelled.getStatus());
        assertEquals(originalAmount, payment.getAmount());

        List<UserNotification> refunds = notifications(
                reservation.tenant(),
                requestId,
                UserNotification.Type.REEMBOLSO_REALIZADO);

        if (shouldRefund) {
            assertEquals(Payment.Status.REEMBOLSADO, payment.getStatus());
            assertEquals(expectedRefund, payment.getRefundedAmount());
            assertEquals(1, refunds.size());
            assertTrue(refunds.get(0).getMessage().contains(expectedRefund + " €"));
        } else {
            assertEquals(Payment.Status.COMPLETADO, payment.getStatus());
            assertNull(payment.getRefundedAmount());
            assertTrue(refunds.isEmpty());
        }

        assertEquals(
                1,
                notifications(
                        reservation.owner(),
                        requestId,
                        UserNotification.Type.RESERVA_CANCELADA).size());
        User tenant = reservation.tenant();
        assertThrows(
                IllegalArgumentException.class,
                () -> rentalRequestService.cancelRental(requestId, tenant));
    }

    @Test
    void paymentPageShowsTheCancellationPolicyBeforePayment() throws Exception {
        Reservation reservation = createReservation(
                PoliticaCancelacion.REEMBOLSABLE_50_PER,
                new BigDecimal("100.00"));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                "usuarioLogueado",
                AuthenticatedUserSession.from(reservation.tenant()));

        mvc.perform(get("/pagos/{requestId}", reservation.request().getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reembolsable al 50 %")))
                .andExpect(content().string(containsString(">Pagar</button>")));
    }

    @Test
    void directReservationWithoutDatesRedirectsWithValidationError() throws Exception {
        Reservation reservation = createReservation(Property.BookingMode.DIRECT);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                "usuarioLogueado",
                AuthenticatedUserSession.from(reservation.tenant()));

        MvcResult homeResult = mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andReturn();
        CsrfToken csrfToken = (CsrfToken) homeResult.getRequest()
                .getAttribute(CsrfToken.class.getName());

        mvc.perform(post("/alquileres/reservar")
                        .session(session)
                        .param(csrfToken.getParameterName(), csrfToken.getToken())
                        .param("origen", "deseos")
                        .param(
                                "propertyId",
                                reservation.request().getProperty().getId().toString())
                        .param("guests", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lista-deseos"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void directReservationWithValidDatesRedirectsToPayment() throws Exception {
        Reservation reservation = createReservation(Property.BookingMode.DIRECT);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                "usuarioLogueado",
                AuthenticatedUserSession.from(reservation.tenant()));

        MvcResult homeResult = mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andReturn();
        CsrfToken csrfToken = (CsrfToken) homeResult.getRequest()
                .getAttribute(CsrfToken.class.getName());

        LocalDate checkIn = LocalDate.now().plusDays(20);
        LocalDate checkOut = checkIn.plusDays(1);

        mvc.perform(post("/alquileres/reservar")
                        .session(session)
                        .param(csrfToken.getParameterName(), csrfToken.getToken())
                        .param("origen", "deseos")
                        .param(
                                "propertyId",
                                reservation.request().getProperty().getId().toString())
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString())
                        .param("guests", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/pagos/*"));
    }

    @Test
    void ownerCannotUseDirectReservationEndpoint() throws Exception {
        Reservation reservation = createReservation(Property.BookingMode.DIRECT);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                "usuarioLogueado",
                AuthenticatedUserSession.from(reservation.owner()));

        MvcResult homeResult = mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andReturn();
        CsrfToken csrfToken = (CsrfToken) homeResult.getRequest()
                .getAttribute(CsrfToken.class.getName());

        LocalDate checkIn = LocalDate.now().plusDays(20);
        LocalDate checkOut = checkIn.plusDays(1);

        mvc.perform(post("/alquileres/reservar")
                        .session(session)
                        .param(csrfToken.getParameterName(), csrfToken.getToken())
                        .param(
                                "propertyId",
                                reservation.request().getProperty().getId().toString())
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString())
                        .param("guests", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void wishlistShowsBookingOptionsForSavedProperty() throws Exception {
        Reservation reservation = createReservation(Property.BookingMode.BOTH);
        wishlistService.addProperty(
                reservation.tenant(),
                reservation.request().getProperty().getId());

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                "usuarioLogueado",
                AuthenticatedUserSession.from(reservation.tenant()));

        mvc.perform(get("/lista-deseos").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-alquilar")))
                .andExpect(content().string(containsString("data-formulario-alquiler")))
                .andExpect(content().string(containsString("Reservar directamente")))
                .andExpect(content().string(containsString("/js/calendario-alquiler.js")));
    }

    private Reservation createReservation(Property.BookingMode bookingMode) {
        return createReservation(
                bookingMode,
                PoliticaCancelacion.REEMBOLSABLE,
                new BigDecimal("100.00"));
    }

    private Reservation createReservation(
            PoliticaCancelacion policy,
            BigDecimal nightlyPrice) {
        return createReservation(
                Property.BookingMode.REQUEST,
                policy,
                nightlyPrice);
    }

    private Reservation createReservation(
            Property.BookingMode bookingMode,
            PoliticaCancelacion policy,
            BigDecimal nightlyPrice) {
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
                new Property.Identity("Piso de prueba", "España", "Madrid", "28001", "Calle de prueba 1", Property.PropertyType.PISO),
                new Property.Capacity(2, 2, 1, 2, Set.of()),
                new Property.Offer("Descripción de prueba", nightlyPrice),
                owner,
                bookingMode,
                policy));

        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(1);
        RentalRequest request = bookingMode == Property.BookingMode.DIRECT
                ? rentalRequestService.reserveImmediately(
                        property.getId(),
                        null,
                        tenant,
                        checkIn,
                        checkOut,
                        1)
                : rentalRequestService.requestRental(
                        property.getId(),
                        null,
                        tenant,
                        checkIn,
                        checkOut,
                        1);

        if (request.getStatus() == RentalRequest.Status.SOLICITADA) {
            request.startPaymentPeriod();
        }

        return new Reservation(tenant, owner, request);
    }

    private Payment pay(Reservation reservation, String paypalEmail) {
        return paymentService.pay(
                reservation.request().getId(),
                reservation.tenant(),
                new PaymentDetails(
                        Payment.Method.PAYPAL,
                        null,
                        null,
                        null,
                        null,
                        paypalEmail));
    }

    private long countNotifications(
            User recipient,
            Long requestId,
            UserNotification.Type type) {
        return notifications(recipient, requestId, type).size();
    }

    private List<UserNotification> notifications(
            User recipient,
            Long requestId,
            UserNotification.Type type) {
        return userNotificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(recipient.getId())
                .stream()
                .filter(notification ->
                        notification.getRentalRequest().getId().equals(requestId))
                .filter(notification -> notification.getType() == type)
                .toList();
    }

    private record Reservation(
            User tenant,
            User owner,
            RentalRequest request) {
    }
}
