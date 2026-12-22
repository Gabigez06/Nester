package es.uclm.nester.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.Property.BookingMode;
import es.uclm.nester.domain.Property.PropertyType;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.RentalRequest.Status;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.domain.UserNotification;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.repository.UserNotificationRepository;
import es.uclm.nester.repository.UserRepository;
import es.uclm.nester.service.PaymentService;
import es.uclm.nester.service.PaymentService.PaymentDetails;
import es.uclm.nester.service.RentalRequestExpirationScheduler;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reservation-flow;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Transactional
class ReservationFlowIntegrationTest {

    private static final String REQUEST = "/alquileres/solicitar";
    private static final String RESERVE = "/alquileres/reservar";
    private static final String OWNER_REQUESTS = "/propietario/solicitudes";
    private static final String TENANT_RESERVATIONS = "/inquilino/reservas";
    private static final String ERROR = "error";
    private static final String SUCCESS = "success";
    private static final LocalDate CHECK_IN = LocalDate.now().plusDays(10);
    private static final LocalDate CHECK_OUT = CHECK_IN.plusDays(3);

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserRepository users;
    @Autowired
    private PropertyRepository properties;
    @Autowired
    private RentalRequestRepository requests;
    @Autowired
    private PaymentRepository payments;
    @Autowired
    private UserNotificationRepository notifications;
    @Autowired
    private PaymentService paymentService;
    @Autowired
    private RentalRequestExpirationScheduler expirationScheduler;

    @Test
    void occupiedDatesAreRejectedButTheCheckoutDayIsAvailable() throws Exception {
        Property home = home(BookingMode.BOTH);
        User firstTenant = account(UserRole.INQUILINO);
        User secondTenant = account(UserRole.INQUILINO);
        book(REQUEST, firstTenant, home, null, CHECK_IN, CHECK_OUT, 1)
                .andExpect(redirectedUrlPattern("/pagos/*"));

        book(REQUEST, secondTenant, home, null, CHECK_OUT.minusDays(1), CHECK_OUT.plusDays(1), 1)
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute(ERROR,
                        "El inmueble o alguna de sus habitaciones ya está ocupado en esas fechas."));
        assertThat(requestsFor(home)).hasSize(1);

        book(RESERVE, secondTenant, home, null, CHECK_OUT, CHECK_OUT.plusDays(1), 1)
                .andExpect(redirectedUrlPattern("/pagos/*"));
        assertThat(requestsFor(home)).hasSize(2);
    }

    @Test
    void roomBookingRequiresAFreeRoomOfThatPropertyAndUsesItsPrice() throws Exception {
        Property shared = sharedHome();
        Property other = sharedHome();
        User tenant = account(UserRole.INQUILINO);
        User secondTenant = account(UserRole.INQUILINO);
        Long firstRoom = shared.getRooms().get(0).getId();
        Long secondRoom = shared.getRooms().get(1).getId();

        book(REQUEST, tenant, shared, null, CHECK_IN, CHECK_OUT, 1)
                .andExpect(flash().attribute(ERROR, "Selecciona una habitación para continuar."));
        book(REQUEST, tenant, shared, other.getRooms().get(0).getId(), CHECK_IN, CHECK_OUT, 1)
                .andExpect(flash().attribute(ERROR, "La habitación no pertenece a este inmueble."));
        assertThat(requestsFor(shared)).isEmpty();

        book(REQUEST, tenant, shared, firstRoom, CHECK_IN, CHECK_OUT, 1)
                .andExpect(redirectedUrlPattern("/pagos/*"));
        assertThat(onlyRequest(shared).getTotalPrice()).isEqualByComparingTo("90.00");

        book(REQUEST, secondTenant, shared, firstRoom, CHECK_IN, CHECK_OUT, 1)
                .andExpect(flash().attribute(ERROR, "La habitación ya está ocupada en esas fechas."));
        book(REQUEST, secondTenant, shared, secondRoom, CHECK_IN, CHECK_OUT, 1)
                .andExpect(redirectedUrlPattern("/pagos/*"));
    }

    @Test
    void invalidStaysAndDisallowedDirectReservationsAreRejected() throws Exception {
        Property home = home(BookingMode.REQUEST);
        User tenant = account(UserRole.INQUILINO);

        book(RESERVE, tenant, home, null, CHECK_IN, CHECK_OUT, 1)
                .andExpect(flash().attribute(ERROR, "Este inmueble no permite reserva inmediata."));
        book(REQUEST, tenant, home, null, CHECK_IN, CHECK_IN, 1)
                .andExpect(flash().attribute(ERROR, "Selecciona fechas válidas de entrada y salida."));
        book(REQUEST, tenant, home, null, LocalDate.now(), CHECK_OUT, 1)
                .andExpect(flash().attribute(ERROR, "La fecha de entrada debe ser, como mínimo, pasado mañana."));
        book(REQUEST, tenant, home, null, CHECK_IN, CHECK_OUT, 5)
                .andExpect(flash().attribute(ERROR, "El número de huéspedes supera la capacidad del inmueble."));
        assertThat(requestsFor(home)).isEmpty();

        book(REQUEST, tenant, home, null, CHECK_IN, CHECK_OUT, 4)
                .andExpect(redirectedUrlPattern("/pagos/*"));
        book(REQUEST, tenant, home, null, CHECK_IN, CHECK_OUT, 1)
                .andExpect(flash().attribute(ERROR,
                        "Ya tienes una solicitud pendiente para este inmueble en esas fechas."));
        assertThat(requestsFor(home)).hasSize(1);
    }

    @Test
    void onlyExpiredPaymentsAreCancelledAndTheirDatesReleased() throws Exception {
        Property home = home(BookingMode.DIRECT);
        User tenant = account(UserRole.INQUILINO);
        book(RESERVE, tenant, home, null, CHECK_IN, CHECK_OUT, 1);
        RentalRequest request = onlyRequest(home);
        String occupied = "/api/propiedades/" + home.getId() + "/fechas-ocupadas";

        expirationScheduler.cancelExpiredPaymentRequests();
        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.PENDIENTE_PAGO);
        mvc.perform(get(occupied)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].checkIn").value(CHECK_IN.toString()));

        ReflectionTestUtils.setField(request, "paymentDeadline", LocalDateTime.now().minusMinutes(1));
        requests.saveAndFlush(request);
        expirationScheduler.cancelExpiredPaymentRequests();

        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.CANCELADA);
        assertThat(notificationTypes(tenant)).containsExactly(UserNotification.Type.PAGO_CADUCADO);
        mvc.perform(get(occupied)).andExpect(jsonPath("$", hasSize(0)));
        book(RESERVE, account(UserRole.INQUILINO), home, null, CHECK_IN, CHECK_OUT, 1)
                .andExpect(redirectedUrlPattern("/pagos/*"));
    }

    @Test
    void ownerApprovesAPaidRequestOnlyOnceAndOtherOwnersCannotManageIt() throws Exception {
        Property home = home(BookingMode.REQUEST);
        User tenant = account(UserRole.INQUILINO);
        RentalRequest request = paidRequest(home, tenant);
        String approve = OWNER_REQUESTS + "/" + request.getId() + "/aprobar";

        mvc.perform(get(OWNER_REQUESTS).session(session(home.getOwner())))
                .andExpect(view().name("solicitudes"))
                .andExpect(model().attribute("solicitudes", hasSize(1)));
        submit(approve, account(UserRole.PROPIETARIO))
                .andExpect(redirectedUrl(OWNER_REQUESTS))
                .andExpect(flash().attribute(ERROR, "Esta solicitud no pertenece a tus inmuebles."));
        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.SOLICITADA);

        submit(approve, home.getOwner()).andExpect(flash().attribute(SUCCESS, "Solicitud aprobada."));
        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.CONFIRMADA);
        submit(approve, home.getOwner())
                .andExpect(flash().attribute(ERROR, "La solicitud ya ha sido gestionada."));
    }

    @Test
    void rejectingAPaidRequestRefundsTheTenant() throws Exception {
        Property home = home(BookingMode.REQUEST);
        User tenant = account(UserRole.INQUILINO);
        RentalRequest request = paidRequest(home, tenant);
        String reject = OWNER_REQUESTS + "/" + request.getId() + "/rechazar";

        submit(reject, home.getOwner())
                .andExpect(redirectedUrl(OWNER_REQUESTS))
                .andExpect(flash().attribute(SUCCESS, "Solicitud rechazada."));

        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.RECHAZADA);
        Payment payment = payments.findByRentalRequestId(request.getId()).orElseThrow();
        assertThat(payment.getStatus()).isEqualTo(Payment.Status.REEMBOLSADO);
        assertThat(payment.getRefundedAmount()).isEqualByComparingTo("300.00");
        submit(reject, home.getOwner())
                .andExpect(flash().attribute(ERROR, "La solicitud ya ha sido gestionada."));
    }

    @Test
    void onlyTheTenantCanCancelAReservation() throws Exception {
        Property home = home(BookingMode.DIRECT);
        User tenant = account(UserRole.INQUILINO);
        book(RESERVE, tenant, home, null, CHECK_IN, CHECK_OUT, 1);
        String cancel = TENANT_RESERVATIONS + "/" + onlyRequest(home).getId() + "/cancelar";

        submit(cancel, account(UserRole.INQUILINO))
                .andExpect(redirectedUrl(TENANT_RESERVATIONS))
                .andExpect(flash().attribute(ERROR, "Esta reserva no pertenece a tu cuenta."));
        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.PENDIENTE_PAGO);

        submit(cancel, tenant)
                .andExpect(redirectedUrl(TENANT_RESERVATIONS))
                .andExpect(flash().attributeExists(SUCCESS));
        assertThat(onlyRequest(home).getStatus()).isEqualTo(Status.CANCELADA);
        submit(cancel, tenant).andExpect(flash().attribute(ERROR,
                "Solo se pueden cancelar solicitudes pendientes o reservas confirmadas."));
    }

    private RentalRequest paidRequest(Property property, User tenant) throws Exception {
        book(REQUEST, tenant, property, null, CHECK_IN, CHECK_OUT, 1);
        RentalRequest request = onlyRequest(property);
        paymentService.pay(request.getId(), tenant, new PaymentDetails(
                Payment.Method.PAYPAL, null, null, null, null, "aprobado@nester.test"));
        return request;
    }

    private ResultActions book(String url, User tenant, Property property, Long roomId,
            LocalDate checkIn, LocalDate checkOut, int guests) throws Exception {
        MockHttpSession session = session(tenant);
        CsrfToken csrf = csrf(session);
        var form = post(url).session(session)
                .param(csrf.getParameterName(), csrf.getToken())
                .param("propertyId", property.getId().toString())
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString())
                .param("guests", Integer.toString(guests));
        if (roomId != null) {
            form.param("roomId", roomId.toString());
        }
        return mvc.perform(form).andExpect(status().is3xxRedirection());
    }

    private ResultActions submit(String url, User user) throws Exception {
        MockHttpSession session = session(user);
        CsrfToken csrf = csrf(session);
        return mvc.perform(post(url).session(session).param(csrf.getParameterName(), csrf.getToken()))
                .andExpect(status().is3xxRedirection());
    }

    private static MockHttpSession session(User user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("usuarioLogueado", AuthenticatedUserSession.from(user));
        return session;
    }

    private CsrfToken csrf(MockHttpSession session) throws Exception {
        return (CsrfToken) mvc.perform(get("/").session(session)).andExpect(status().isOk())
                .andReturn().getRequest().getAttribute(CsrfToken.class.getName());
    }

    private User account(UserRole role) {
        return users.save(new User("Cuenta", "Prueba", UUID.randomUUID() + "@example.test",
                "600000001", "hash", role));
    }

    private Property home(BookingMode mode) {
        return properties.saveAndFlush(property(PropertyType.PISO, new BigDecimal("100.00"), mode));
    }

    private Property sharedHome() {
        Property property = property(PropertyType.HABITACION, null, BookingMode.REQUEST);
        property.addRoom("Habitación A", 2, new BigDecimal("30.00"));
        property.addRoom("Habitación B", 2, new BigDecimal("40.00"));
        return properties.saveAndFlush(property);
    }

    private Property property(PropertyType type, BigDecimal price, BookingMode mode) {
        return new Property(
                new Property.Details("Alojamiento de prueba",
                        new Property.Location("España", "Madrid", "28001", "Calle de prueba 1"),
                        type, new Property.Layout(2, 2, 1, 4), Set.of(), "Descripción de prueba"),
                new Property.Offer(price, mode), account(UserRole.PROPIETARIO));
    }

    private List<RentalRequest> requestsFor(Property property) {
        return requests.findByProperty_Id(property.getId());
    }

    private RentalRequest onlyRequest(Property property) {
        assertThat(requestsFor(property)).hasSize(1);
        return requestsFor(property).get(0);
    }

    private List<UserNotification.Type> notificationTypes(User user) {
        return notifications.findByRecipientIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(UserNotification::getType).toList();
    }
}
