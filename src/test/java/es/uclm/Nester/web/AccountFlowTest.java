package es.uclm.Nester.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.UserNotification;
import es.uclm.Nester.config.AuthenticatedUserSession;
import es.uclm.Nester.repository.UserRepository;
import es.uclm.Nester.repository.PropertyRepository;
import es.uclm.Nester.repository.RentalRequestRepository;
import es.uclm.Nester.repository.UserNotificationRepository;
import es.uclm.Nester.service.PropertyService;
import es.uclm.Nester.service.UserService;
import es.uclm.Nester.service.AccountSupportService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:account-flow-tests;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.show-sql=false",
        "spring.h2.console.enabled=true"
})
@AutoConfigureMockMvc
class AccountFlowTest {

    private static final String PASSWORD = "Demo-segura-123";
    private static final String NEW_PASSWORD = "Nueva-segura-456";
    private static final String REGISTRATION = "/registro";
    private static final String CONFIRMATION = "/registro/confirmar";
    private static final String LOGIN = "/login";
    private static final String VERIFICATION = "/login/verificar";
    private static final String RESEND = "/login/reenviar";
    private static final String RESERVATIONS = "/inquilino/reservas";
    private static final String NOTIFICATIONS = "/notificaciones";
    private static final String NOTIFICATION_MESSAGE = "Tu solicitud de alojamiento ha sido rechazada.";
    private static final String RECOVERY = "/recuperar-contrasena";
    private static final String RESET = "/restablecer-contrasena";
    private static final String RECOVERY_MESSAGE =
            "Si existe una cuenta con ese correo, recibirás un enlace para restablecer la contraseña.";
    private static final Pattern LOGIN_CODE = Pattern.compile("\\b[0-9]{6}\\b");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository users;

    @Autowired
    private PropertyRepository properties;

    @Autowired
    private RentalRequestRepository rentalRequests;

    @Autowired
    private UserNotificationRepository notifications;

    @Autowired
    private PropertyService propertyService;

    @Autowired
    private AccountSupportService accountSupportService;

    @Autowired
    private JdbcTemplate database;

    @MockitoBean
    private JavaMailSender mailSender;

    private final BlockingQueue<SimpleMailMessage> inbox = new LinkedBlockingQueue<>();
    private final AtomicBoolean failNextMail = new AtomicBoolean();

    @BeforeEach
    void captureMail() {
        inbox.clear();
        failNextMail.set(false);

        doAnswer(invocation -> {
            if (failNextMail.getAndSet(false)) {
                throw new MailSendException("Fallo SMTP simulado");
            }

            SimpleMailMessage message = invocation.getArgument(0);
            inbox.add(new SimpleMailMessage(message));
            return null;
        }).when(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void registrationCreatesAccountOnlyAfterConfirmationAndConsumesTheLink() throws Exception {
        String email = newEmail();
        MockHttpSession browser = new MockHttpSession();

        mvc.perform(form(REGISTRATION, REGISTRATION, browser).param("email", email))
                .andExpect(redirectedUrl(REGISTRATION));
        URI link = takeLink(email, "Confirma tu correo", CONFIRMATION);
        mvc.perform(get(link.getRawPath() + "?" + link.getRawQuery()).session(new MockHttpSession()))
                .andExpect(status().isOk());
        assertThat(users.findByEmail(email)).isEmpty();

        mvc.perform(confirmationForm(browser, link, "corta"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", "La contraseña debe tener al menos 8 caracteres."));
        assertThat(users.findByEmail(email)).isEmpty();

        mvc.perform(confirmationForm(browser, link, PASSWORD)).andExpect(redirectedUrl(LOGIN));
        assertThat(users.findByEmail(email)).map(User::getRole).contains(UserRole.INQUILINO);

        mvc.perform(form(REGISTRATION, CONFIRMATION, browser).param("token", token(link))
                        .params(registrationFields(PASSWORD)))
                .andExpect(redirectedUrl(REGISTRATION))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void emptySupportAndRecoveryInputsReturnControlledResponses() throws Exception {
        MockHttpSession browser = new MockHttpSession();

        mvc.perform(form("/login/ayuda", "/login/ayuda", browser))
                .andExpect(status().isOk())
                .andExpect(view().name("ayuda-acceso"))
                .andExpect(model().attributeExists("validationError"));
        assertThatThrownBy(() -> accountSupportService.sendRequest(null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);

        mvc.perform(form(RECOVERY, RECOVERY, browser))
                .andExpect(redirectedUrl(RECOVERY))
                .andExpect(flash().attributeExists("message"));

        User account = createAccount();
        requestReset(browser, account.getEmail());
        URI resetLink = takeLink(account.getEmail(), "Restablece tu contraseña", RESET);
        mvc.perform(resetForm(browser, resetLink, "", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("restablecer-contrasena"))
                .andExpect(model().attribute("error", "La contraseña es obligatoria."));
    }

    @Test
    void registrationRejectsMalformedEmailAndExpiredLink() throws Exception {
        MockHttpSession browser = new MockHttpSession();
        mvc.perform(form(REGISTRATION, REGISTRATION, browser).param("email", "ana..demo@example.com"))
                .andExpect(redirectedUrl(REGISTRATION))
                .andExpect(flash().attribute("error", "El formato del email no es válido."));
        assertThat(inbox).isEmpty();

        String email = newEmail();
        mvc.perform(form(REGISTRATION, REGISTRATION, browser).param("email", email))
                .andExpect(redirectedUrl(REGISTRATION));
        URI link = takeLink(email, "Confirma tu correo", CONFIRMATION);
        assertThat(database.update("update pending_registrations set expires_at = ? where email = ?",
                past(), email)).isEqualTo(1);

        mvc.perform(get(link.getRawPath() + "?" + link.getRawQuery()).session(browser))
                .andExpect(redirectedUrl(REGISTRATION));
        mvc.perform(form(REGISTRATION, CONFIRMATION, browser).param("token", token(link))
                        .params(registrationFields(PASSWORD)))
                .andExpect(redirectedUrl(REGISTRATION));
        assertThat(users.findByEmail(email)).isEmpty();
    }

    @Test
    void loginRequiresCodeInTheSameBrowserAndRenewsTheSession() throws Exception {
        User account = createAccount();
        MockHttpSession browser = new MockHttpSession();

        mvc.perform(form(LOGIN, LOGIN, browser).param("email", account.getEmail()).param("password", "incorrecta"))
                .andExpect(redirectedUrl(LOGIN))
                .andExpect(flash().attribute("error", "Email o contraseña incorrectos."));
        assertThat(inbox).isEmpty();

        String code = requestLoginCode(browser, account.getEmail(), PASSWORD);
        mvc.perform(get(RESERVATIONS).session(browser)).andExpect(redirectedUrl(LOGIN));
        mvc.perform(form(LOGIN, VERIFICATION, new MockHttpSession()).param("code", code))
                .andExpect(redirectedUrl(LOGIN));

        String pendingSessionId = browser.getId();
        MockHttpSession signedIn = confirmLogin(browser, code);
        assertThat(signedIn.getId()).isNotEqualTo(pendingSessionId);
        assertThat(signedIn.getAttribute("usuarioLogueado"))
                .isInstanceOf(AuthenticatedUserSession.class)
                .isNotInstanceOf(User.class);
        mvc.perform(get(RESERVATIONS).session(signedIn)).andExpect(status().isOk());

        mvc.perform(form("/", "/logout", signedIn)).andExpect(status().is3xxRedirection());
        assertThat(signedIn.isInvalid()).isTrue();
        mvc.perform(form(LOGIN, VERIFICATION, new MockHttpSession()).param("code", code))
                .andExpect(redirectedUrl(LOGIN));
    }

    @Test
    void securityDeniesOwnerRoutesToAnAuthenticatedTenant() throws Exception {
        User account = createAccount();
        MockHttpSession browser = new MockHttpSession();
        MockHttpSession signedIn = confirmLogin(browser, requestLoginCode(browser, account.getEmail(), PASSWORD));

        mvc.perform(get("/propietario/solicitudes").session(signedIn))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedRecipientOpensNotificationAndMarksItAsRead() throws Exception {
        User recipient = createAccount();
        UserNotification notification = createUnreadNotification(recipient);
        MockHttpSession browser = new MockHttpSession();
        MockHttpSession signedIn = confirmLogin(browser, requestLoginCode(browser, recipient.getEmail(), PASSWORD));

        assertReadNotificationDetail(signedIn, notification);
    }

    @Test
    void anonymousRecipientReturnsToNotificationAfterVerifyingLogin() throws Exception {
        User recipient = createAccount();
        UserNotification notification = createUnreadNotification(recipient);
        String detail = NOTIFICATIONS + "/" + notification.getId();

        MvcResult anonymousAccess = mvc.perform(get(detail))
                .andExpect(redirectedUrl(LOGIN))
                .andReturn();
        MockHttpSession browser = (MockHttpSession) anonymousAccess.getRequest().getSession(false);
        assertThat(browser).isNotNull();
        assertThat(browser.getAttribute(UserNotificationController.PENDING_NOTIFICATION_ID))
                .isEqualTo(notification.getId());
        assertThat(notifications.findById(notification.getId())).map(UserNotification::isRead).contains(false);

        String code = requestLoginCode(browser, recipient.getEmail(), PASSWORD);
        MvcResult verified = mvc.perform(form(VERIFICATION, VERIFICATION, browser).param("code", code))
                .andExpect(redirectedUrl(detail))
                .andReturn();
        MockHttpSession signedIn = (MockHttpSession) verified.getRequest().getSession(false);
        assertThat(signedIn.getAttribute(UserNotificationController.PENDING_NOTIFICATION_ID)).isNull();

        assertReadNotificationDetail(signedIn, notification);
    }

    @Test
    void anotherAccountCannotOpenOrMarkNotificationAsRead() throws Exception {
        UserNotification notification = createUnreadNotification(createAccount());
        User otherAccount = createAccount();
        MockHttpSession browser = new MockHttpSession();
        MockHttpSession signedIn = confirmLogin(browser, requestLoginCode(browser, otherAccount.getEmail(), PASSWORD));

        mvc.perform(get(NOTIFICATIONS + "/" + notification.getId()).session(signedIn))
                .andExpect(status().isNotFound());
        assertThat(notifications.findById(notification.getId())).map(UserNotification::isRead).contains(false);
    }

    @Test
    void destinationSearchTreatsLikeWildcardsAsLiteralCharacters() {
        User owner = userService.register(
                "Ana", "Propietaria", newEmail(), "612345678", PASSWORD, UserRole.PROPIETARIO);
        properties.save(property(owner, "Alojamiento 10%", "Madrid"));
        properties.save(property(owner, "Alojamiento 10X", "Barcelona"));
        properties.save(property(owner, "Alojamiento 10_", "Sevilla"));
        properties.save(property(owner, "Alojamiento 10A", "Valencia"));

        assertThat(propertyService.buscarAlojamiento("10%", null))
                .extracting(Property::getTitle)
                .containsExactly("Alojamiento 10%");
        assertThat(propertyService.buscarAlojamiento("10_", null))
                .extracting(Property::getTitle)
                .containsExactly("Alojamiento 10_");
    }

    @Test
    void resendingReplacesTheCodeAndPreservesTheAttemptLimit() throws Exception {
        User account = createAccount();
        MockHttpSession browser = new MockHttpSession();
        String previousCode = requestLoginCode(browser, account.getEmail(), PASSWORD);
        String wrong = "000000".equals(previousCode) ? "000001" : "000000";
        mvc.perform(form(VERIFICATION, VERIFICATION, browser).param("code", wrong))
                .andExpect(redirectedUrl(VERIFICATION))
                .andExpect(flash().attributeExists("error"));

        mvc.perform(form(VERIFICATION, RESEND, browser))
                .andExpect(redirectedUrl(VERIFICATION))
                .andExpect(flash().attribute("error", "Espera un minuto entre solicitudes de código."));
        assertThat(inbox).isEmpty();

        assertThat(database.update("update email_login_challenges set sent_at = ? where user_id = ?",
                past(), account.getId())).isEqualTo(1);
        mvc.perform(form(VERIFICATION, RESEND, browser))
                .andExpect(redirectedUrl(VERIFICATION));
        String replacement = takeCode(account.getEmail());
        assertThat(replacement).isNotEqualTo(previousCode);

        for (int attempt = 0; attempt < 4; attempt++) {
            mvc.perform(form(VERIFICATION, VERIFICATION, browser).param("code", previousCode))
                    .andExpect(redirectedUrl(VERIFICATION))
                    .andExpect(flash().attributeExists("error"));
        }

        mvc.perform(get(VERIFICATION).session(browser)).andExpect(redirectedUrl(LOGIN));
        mvc.perform(form(LOGIN, VERIFICATION, browser).param("code", replacement))
                .andExpect(redirectedUrl(LOGIN));
        mvc.perform(get(RESERVATIONS).session(browser)).andExpect(redirectedUrl(LOGIN));
    }

    @Test
    void expiredLoginCodeCannotOpenASession() throws Exception {
        User account = createAccount();
        MockHttpSession browser = new MockHttpSession();
        String code = requestLoginCode(browser, account.getEmail(), PASSWORD);
        assertThat(database.update("update email_login_challenges set expires_at = ? where user_id = ?",
                past(), account.getId())).isEqualTo(1);

        mvc.perform(form(LOGIN, VERIFICATION, browser).param("code", code))
                .andExpect(redirectedUrl(VERIFICATION));
        mvc.perform(get(VERIFICATION).session(browser)).andExpect(redirectedUrl(LOGIN));
        mvc.perform(get(RESERVATIONS).session(browser)).andExpect(redirectedUrl(LOGIN));
    }

    @Test
    void recoveryChangesPasswordAndInvalidatesPreviousSessionsAndCodes() throws Exception {
        User account = createAccount();
        String email = account.getEmail();
        MockHttpSession signIn = new MockHttpSession();
        MockHttpSession signedIn = confirmLogin(signIn, requestLoginCode(signIn, email, PASSWORD));
        MockHttpSession pending = new MockHttpSession();
        String pendingCode = requestLoginCode(pending, email, PASSWORD);

        MockHttpSession recovery = new MockHttpSession();
        requestReset(recovery, email);
        URI link = takeLink(email, "Restablece tu contraseña", RESET);
        mvc.perform(resetForm(recovery, link, NEW_PASSWORD, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", "Las contraseñas no coinciden."));

        mvc.perform(resetForm(recovery, link, NEW_PASSWORD, NEW_PASSWORD))
                .andExpect(redirectedUrl(LOGIN));
        SimpleMailMessage notice = takeMail(email, "Has cambiado tu contraseña");
        assertThat(notice.getText()).doesNotContain(PASSWORD, NEW_PASSWORD);

        mvc.perform(get(link.getRawPath() + "?" + link.getRawQuery()).session(recovery))
                .andExpect(redirectedUrl(RECOVERY));
        mvc.perform(get(RESERVATIONS).session(signedIn)).andExpect(redirectedUrl(LOGIN));
        mvc.perform(form(LOGIN, VERIFICATION, pending).param("code", pendingCode))
                .andExpect(redirectedUrl(VERIFICATION));
        mvc.perform(get(VERIFICATION).session(pending)).andExpect(redirectedUrl(LOGIN));

        mvc.perform(form(LOGIN, LOGIN, recovery).param("email", email).param("password", PASSWORD))
                .andExpect(redirectedUrl(LOGIN))
                .andExpect(flash().attribute("error", "Email o contraseña incorrectos."));
        MockHttpSession newSession = confirmLogin(recovery, requestLoginCode(recovery, email, NEW_PASSWORD));
        mvc.perform(get(RESERVATIONS).session(newSession)).andExpect(status().isOk());
    }

    @Test
    void recoveryUsesGenericResponseAndRejectsAnExpiredLink() throws Exception {
        User account = createAccount();
        MockHttpSession browser = new MockHttpSession();

        requestReset(browser, newEmail());
        requestReset(browser, account.getEmail());
        URI link = takeLink(account.getEmail(), "Restablece tu contraseña", RESET);
        assertThat(database.update("update password_reset_requests set expires_at = ? where user_id = ?",
                past(), account.getId())).isEqualTo(1);

        mvc.perform(get(link.getRawPath() + "?" + link.getRawQuery()).session(browser))
                .andExpect(redirectedUrl(RECOVERY));
        mvc.perform(form(RECOVERY, RESET, browser).param("token", token(link))
                        .param("password", NEW_PASSWORD).param("repeatedPassword", NEW_PASSWORD))
                .andExpect(redirectedUrl(RECOVERY));
        assertThat(userService.login(account.getEmail(), PASSWORD).getId()).isEqualTo(account.getId());
    }

    @Test
    void recoveryCanBeRetriedWhenTheMailServerFails() throws Exception {
        User account = createAccount();
        MockHttpSession browser = new MockHttpSession();
        failNextMail.set(true);

        requestReset(browser, account.getEmail());
        requestReset(browser, account.getEmail());

        URI link = takeLink(account.getEmail(), "Restablece tu contraseña", RESET);
        mvc.perform(get(link.getRawPath() + "?" + link.getRawQuery()).session(browser))
                .andExpect(status().isOk());
    }

    private User createAccount() {
        return userService.register("Ana", "Demo", newEmail(), "612345678", PASSWORD, UserRole.INQUILINO);
    }

    private UserNotification createUnreadNotification(User recipient) {
        User owner = userService.register(
                "Pablo", "Demo", newEmail(), "612345678", PASSWORD, UserRole.PROPIETARIO);
        Property accommodation = properties.save(property(owner, "Alojamiento de prueba", "Madrid"));
        LocalDate checkIn = LocalDate.now().plusDays(1);
        RentalRequest request = new RentalRequest(
                accommodation, recipient, checkIn, checkIn.plusDays(2), 1, new BigDecimal("50.00"));
        request.reject();
        return notifications.save(new UserNotification(recipient, rentalRequests.save(request),
                UserNotification.Type.SOLICITUD_RECHAZADA, NOTIFICATION_MESSAGE));
    }

    private void assertReadNotificationDetail(MockHttpSession browser, UserNotification notification)
            throws Exception {
        mvc.perform(get(NOTIFICATIONS + "/" + notification.getId()).session(browser))
                .andExpect(status().isOk())
                .andExpect(view().name("notificaciones"))
                .andExpect(model().attribute("detalleNotificacion", true))
                .andExpect(model().attribute("notificacionesNoLeidas", 0L))
                .andExpect(content().string(containsString(NOTIFICATION_MESSAGE)))
                .andExpect(content().string(containsString("Leída")));
        assertThat(notifications.findById(notification.getId())).map(UserNotification::isRead).contains(true);
    }

    private static Property property(User owner, String title, String city) {
        return new Property(
                title,
                "España",
                city,
                "28001",
                "Calle 1",
                Property.PropertyType.PISO,
                2,
                2,
                1,
                2,
                Set.of(),
                "Alojamiento de prueba",
                new BigDecimal("25.00"),
                owner,
                Property.BookingMode.REQUEST);
    }

    private static String newEmail() {
        return "demo-" + UUID.randomUUID() + "@example.com";
    }

    private static OffsetDateTime past() {
        return OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(2);
    }

    private void requestReset(MockHttpSession browser, String email) throws Exception {
        mvc.perform(form(RECOVERY, RECOVERY, browser).param("email", email))
                .andExpect(redirectedUrl(RECOVERY))
                .andExpect(flash().attribute("message", RECOVERY_MESSAGE));
    }

    private String requestLoginCode(MockHttpSession browser, String email, String password) throws Exception {
        mvc.perform(form(LOGIN, LOGIN, browser).param("email", email).param("password", password))
                .andExpect(redirectedUrl(VERIFICATION));
        return takeCode(email);
    }

    private MockHttpSession confirmLogin(MockHttpSession browser, String code) throws Exception {
        MvcResult result = mvc.perform(form(VERIFICATION, VERIFICATION, browser).param("code", code))
                .andExpect(redirectedUrl("/"))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private MockHttpServletRequestBuilder confirmationForm(MockHttpSession browser, URI link, String password)
            throws Exception {
        return form(link.getRawPath() + "?" + link.getRawQuery(), CONFIRMATION, browser)
                .param("token", token(link))
                .params(registrationFields(password));
    }

    private MockHttpServletRequestBuilder resetForm(MockHttpSession browser, URI link,
            String password, String repeatedPassword) throws Exception {
        return form(link.getRawPath() + "?" + link.getRawQuery(), RESET, browser)
                .param("token", token(link))
                .param("password", password)
                .param("repeatedPassword", repeatedPassword);
    }

    private MockHttpServletRequestBuilder form(String page, String action, MockHttpSession browser) throws Exception {
        MvcResult result = mvc.perform(get(page).session(browser)).andExpect(status().isOk()).andReturn();
        CsrfToken token = (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
        assertThat(token).as("token CSRF al abrir %s", page).isNotNull();
        return post(action).session(browser).param(token.getParameterName(), token.getToken());
    }

    private static MultiValueMap<String, String> registrationFields(String password) {
        MultiValueMap<String, String> fields = new LinkedMultiValueMap<>();
        fields.add("name", "Ana");
        fields.add("surname", "Demo");
        fields.add("phone", "612345678");
        fields.add("password", password);
        fields.add("role", "INQUILINO");
        return fields;
    }

    private String takeCode(String email) throws InterruptedException {
        SimpleMailMessage message = takeMail(email, "Tu código de inicio de sesión");
        Matcher matcher = LOGIN_CODE.matcher(message.getText());
        assertThat(matcher.find()).as("código de seis cifras").isTrue();
        return matcher.group();
    }

    private URI takeLink(String email, String subject, String path) throws InterruptedException {
        return takeMail(email, subject).getText().lines()
                .filter(line -> line.startsWith("http://") || line.startsWith("https://"))
                .map(URI::create)
                .filter(uri -> path.equals(uri.getPath()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("El correo no contiene el enlace para " + path));
    }

    private SimpleMailMessage takeMail(String email, String subject) throws InterruptedException {
        SimpleMailMessage message = inbox.poll(5, TimeUnit.SECONDS);
        assertThat(message).as("correo de %s para %s", subject, email).isNotNull();
        assertThat(message.getTo()).containsExactly(email);
        assertThat(message.getSubject()).contains(subject);
        return message;
    }

    private static String token(URI link) {
        return UriComponentsBuilder.fromUri(link).build().getQueryParams().getFirst("token");
    }
}
