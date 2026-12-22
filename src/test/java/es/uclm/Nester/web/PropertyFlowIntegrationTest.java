package es.uclm.nester.web;

import static es.uclm.nester.domain.Property.BookingMode.BOTH;
import static es.uclm.nester.domain.Property.BookingMode.DIRECT;
import static es.uclm.nester.domain.Property.BookingMode.REQUEST;
import static es.uclm.nester.domain.Property.Complement.COCINA;
import static es.uclm.nester.domain.Property.Complement.WIFI;
import static es.uclm.nester.domain.Property.PoliticaCancelacion.NO_REEMBOLSABLE;
import static es.uclm.nester.domain.Property.PoliticaCancelacion.REEMBOLSABLE;
import static es.uclm.nester.domain.Property.PropertyType.CASA;
import static es.uclm.nester.domain.Property.PropertyType.HABITACION;
import static es.uclm.nester.domain.Property.PropertyType.PISO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.PropertyRoom;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.domain.UserNotification;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.repository.UserNotificationRepository;
import es.uclm.nester.repository.UserRepository;
import es.uclm.nester.service.PropertyService;
import es.uclm.nester.service.WishlistService;
import jakarta.persistence.EntityManager;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:property-flow;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Transactional
class PropertyFlowIntegrationTest {

    private static final String PUBLISH = "/propiedades/nueva";
    private static final String OWNER_PROPERTIES = "/propietario/propiedades";
    private static final String ERROR = "error";
    private static final BigDecimal HOME_PRICE = new BigDecimal("110.00");

    @TempDir
    static Path uploads;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PropertyRepository properties;
    @Autowired
    private UserRepository users;
    @Autowired
    private RentalRequestRepository rentals;
    @Autowired
    private PaymentRepository payments;
    @Autowired
    private UserNotificationRepository notifications;
    @Autowired
    private PropertyService propertyService;
    @Autowired
    private WishlistService wishlistService;

    @DynamicPropertySource
    static void uploadDirectory(DynamicPropertyRegistry registry) {
        registry.add("nester.uploads.directory", () -> uploads.toString());
    }

    @ParameterizedTest
    @EnumSource(value = Property.PropertyType.class, names = {"CASA", "PISO"})
    void ownerPublishesWholeDwellingAndRoomFieldsDoNotAlterItsOffer(Property.PropertyType type)
            throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);

        mvc.perform(get(PUBLISH).session(browser.session()))
                .andExpect(status().isOk())
                .andExpect(view().name("publicar"))
                .andExpect(model().attribute("edicion", false));
        mvc.perform(form(PUBLISH, browser, "  Vivienda de prueba  ", type)
                        .param("pricePerNight", HOME_PRICE.toPlainString())
                        .param("complements", "WIFI", "COCINA")
                        .param("roomNames", "Campo residual")
                        .param("roomCapacities", "2")
                        .param("roomPrices", "25.00"))
                .andExpect(redirectedUrl(OWNER_PROPERTIES));

        reload();
        Property posted = onlyProperty(owner);
        assertThat(posted.getTitle()).isEqualTo("Vivienda de prueba");
        assertThat(posted.getPostalCode()).isEqualTo("03105");
        assertThat(posted.getType()).isEqualTo(type);
        assertThat(posted.getPricePerNight()).isEqualByComparingTo(HOME_PRICE);
        assertThat(posted.getDisplayPricePerNight()).isEqualByComparingTo(HOME_PRICE);
        assertThat(posted.isRoomOnly()).isFalse();
        assertThat(posted.getRooms()).isEmpty();
        assertThat(posted.getComplements()).containsExactlyInAnyOrder(WIFI, COCINA);
        mvc.perform(get(OWNER_PROPERTIES).session(browser.session()))
                .andExpect(status().isOk())
                .andExpect(view().name("propiedades-propietario"))
                .andExpect(model().attribute("inmuebles", List.of(posted)));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void roomPublicationAcceptsOneUpToTheDeclaredNumberAndUsesTheLowestRoomPrice(int roomCount)
            throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        MockMultipartHttpServletRequestBuilder publication = form(PUBLISH, browser, "Habitaciones Prado", HABITACION)
                .param("pricePerNight", "999");
        if (roomCount == 1) {
            rooms(publication, room("Norte", "1", "49.00"));
        } else {
            rooms(publication, room("Norte", "1", "49.00"), room("Patio", "2", "31.00"));
        }

        mvc.perform(publication).andExpect(redirectedUrl(OWNER_PROPERTIES));
        reload();
        Property posted = onlyProperty(owner);
        assertThat(posted.isRoomOnly()).isTrue();
        assertThat(posted.getPricePerNight()).isNull();
        assertThat(posted.getRooms()).hasSize(roomCount).allSatisfy(room ->
                assertThat(room.getProperty().getId()).isEqualTo(posted.getId()));
        assertThat(posted.getDisplayPricePerNight()).isEqualByComparingTo(roomCount == 1 ? "49.00" : "31.00");
        assertThat(posted.getRooms()).extracting(PropertyRoom::getName).contains("Norte");
        mvc.perform(get(OWNER_PROPERTIES + "/{id}/editar", posted.getId()).session(browser.session()))
                .andExpect(status().isOk())
                .andExpect(view().name("publicar"))
                .andExpect(model().attribute("edicion", true))
                .andExpect(model().attribute("habitaciones", hasSize(roomCount)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            postalCode | 31A05 | El código postal solo puede contener números.
            postalCode | 31-05 | El código postal solo puede contener números.
            pricePerNight | 0 | El precio por noche debe ser mayor que cero.
            politicaCancelacion | REEMBOLSABLE_90_PER | Selecciona una política de cancelación para nuevas publicaciones.
            """)
    void invalidWholeDwellingDoesNotPersistOrLeaveUploadedFiles(String field, String value, String message)
            throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        List<Path> filesBeforeRequest = uploadedFiles();
        MockMultipartHttpServletRequestBuilder publication = form(PUBLISH, browser, "Vivienda inválida", CASA)
                .file(image("portada.png", (byte) 12))
                .param("pricePerNight", HOME_PRICE.toPlainString());

        mvc.perform(publication.with(request -> {
                    request.setParameter(field, value);
                    return request;
                }))
                .andExpect(redirectedUrl(PUBLISH))
                .andExpect(flash().attribute(ERROR, message));
        assertThat(properties.findByOwnerId(owner.getId())).isEmpty();
        assertThat(uploadedFiles()).containsExactlyInAnyOrderElementsOf(filesBeforeRequest);
    }

    @ParameterizedTest
    @MethodSource("invalidRoomOffers")
    void invalidRoomOffersAreRejectedBeforeAnyPropertyIsPublished(List<RoomInput> input, String message)
            throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        MockMultipartHttpServletRequestBuilder publication = form(PUBLISH, browser, "Oferta inválida", HABITACION);
        rooms(publication, input.toArray(RoomInput[]::new));

        mvc.perform(publication)
                .andExpect(redirectedUrl(PUBLISH))
                .andExpect(flash().attribute(ERROR, message));
        assertThat(properties.findByOwnerId(owner.getId())).isEmpty();
    }

    static Stream<Arguments> invalidRoomOffers() {
        return Stream.of(
                Arguments.of(List.of(), "Debes ofertar al menos una habitación."),
                Arguments.of(List.of(room("A", "1", "30"), room("B", "1", "31"), room("C", "1", "32")),
                        "No puedes ofertar más habitaciones que las que tiene el inmueble."),
                Arguments.of(List.of(room("Norte", "1", "30"), room("norte", "1", "31")),
                        "Los nombres de las habitaciones no pueden repetirse."),
                Arguments.of(List.of(room("Norte", "3", "30"), room("Patio", "2", "31")),
                        "La capacidad ofertada por habitaciones no puede superar la capacidad total del inmueble."),
                Arguments.of(List.of(room(" ", "1", "30")), "El nombre de la habitación es obligatorio."),
                Arguments.of(List.of(room("Norte", "0", "30")), "La capacidad de cada habitación debe ser al menos 1."),
                Arguments.of(List.of(room("Norte", "1", "0")), "El precio de cada habitación debe ser positivo."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"roomNames", "roomCapacities", "roomPrices"})
    void partiallySubmittedRoomDetailsAreRejected(String providedField) throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        String value = providedField.equals("roomNames") ? "Norte" : "1";
        mvc.perform(form(PUBLISH, browser, "Oferta incompleta", HABITACION).param(providedField, value))
                .andExpect(redirectedUrl(PUBLISH))
                .andExpect(flash().attribute(ERROR, "Completa nombre, capacidad y precio para cada habitación."));
        assertThat(properties.findByOwnerId(owner.getId())).isEmpty();
    }

    @Test
    void onlyTheOwnerCanSeeEditOrDeleteTheProperty() throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        User otherOwner = account(UserRole.PROPIETARIO);
        Browser otherBrowser = browser(otherOwner);
        Browser tenant = browser(account(UserRole.INQUILINO));
        Property property = propertyService.publish(property(owner, "Vivienda original", PISO, BOTH, Set.of()));
        String edit = OWNER_PROPERTIES + "/" + property.getId() + "/editar";
        String delete = OWNER_PROPERTIES + "/" + property.getId() + "/borrar";
        String permissionError = "No tienes permiso para modificar este inmueble.";

        mvc.perform(get(PUBLISH)).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get(OWNER_PROPERTIES).session(tenant.session())).andExpect(status().isForbidden());
        mvc.perform(form(PUBLISH, tenant, "Vivienda del inquilino", CASA)
                        .param("pricePerNight", "100"))
                .andExpect(status().isForbidden());
        mvc.perform(get(OWNER_PROPERTIES).session(otherBrowser.session()))
                .andExpect(model().attribute("inmuebles", hasSize(0)));
        mvc.perform(get(edit).session(otherBrowser.session()))
                .andExpect(redirectedUrl(OWNER_PROPERTIES))
                .andExpect(flash().attribute(ERROR, permissionError));
        mvc.perform(form(edit, otherBrowser, "Cambio ajeno", PISO).param("pricePerNight", "99"))
                .andExpect(redirectedUrl(edit))
                .andExpect(flash().attribute(ERROR, permissionError));
        mvc.perform(post(delete).session(otherBrowser.session())
                        .param(otherBrowser.csrf().getParameterName(), otherBrowser.csrf().getToken()))
                .andExpect(redirectedUrl(OWNER_PROPERTIES))
                .andExpect(flash().attribute(ERROR, permissionError));

        reload();
        assertThat(onlyProperty(owner).getTitle()).isEqualTo("Vivienda original");
    }

    @Test
    void aRoomReferencedByARequestCannotBeRemovedAndItsIdentifierSurvivesEdits() throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        User tenant = account(UserRole.INQUILINO);
        Property property = property(owner, "Habitaciones", HABITACION, BOTH, Set.of());
        property.addRoom("Norte", 1, new BigDecimal("35.00"));
        property.addRoom("Patio", 1, new BigDecimal("30.00"));
        propertyService.publish(property);
        PropertyRoom referencedRoom = property.getRooms().get(0);
        Long roomId = referencedRoom.getId();
        LocalDate checkIn = LocalDate.now().plusDays(12);
        RentalRequest reservation = openedRequest(property, referencedRoom, tenant, checkIn);
        Long reservationId = rentals.saveAndFlush(reservation).getId();
        String edit = OWNER_PROPERTIES + "/" + property.getId() + "/editar";

        mvc.perform(rooms(form(edit, browser, "Cambio no permitido", HABITACION), room("Patio", "1", "35")))
                .andExpect(redirectedUrl(edit))
                .andExpect(flash().attribute(ERROR, "No puedes retirar una habitación con solicitudes o reservas asociadas."));
        reload();
        assertThat(onlyProperty(owner).getTitle()).isEqualTo("Habitaciones");
        assertThat(onlyProperty(owner).getRooms()).extracting(PropertyRoom::getName)
                .containsExactlyInAnyOrder("Norte", "Patio");

        mvc.perform(rooms(form(edit, browser, "Oferta actualizada", HABITACION),
                        room("norte", "2", "42"), room("Terraza", "2", "48")))
                .andExpect(redirectedUrl(OWNER_PROPERTIES))
                .andExpect(flash().attribute("mensaje", "La propiedad se ha actualizado correctamente."));
        reload();
        Property refreshed = onlyProperty(owner);
        assertThat(refreshed.getTitle()).isEqualTo("Oferta actualizada");
        assertThat(refreshed.getRooms()).extracting(PropertyRoom::getName)
                .containsExactlyInAnyOrder("norte", "Terraza");
        PropertyRoom retained = refreshed.getRooms().stream().filter(room -> room.getId().equals(roomId))
                .findFirst().orElseThrow();
        assertThat(retained.getGuestCapacity()).isEqualTo(2);
        assertThat(retained.getPricePerNight()).isEqualByComparingTo("42.00");
        assertThat(rentals.findById(reservationId).orElseThrow().getRoom().getId()).isEqualTo(roomId);
    }

    @Test
    void editingImagesKeepsUnaffectedMediaAndCleansUpAnInvalidReplacement() throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        mvc.perform(form(PUBLISH, browser, "Vivienda con fotos", CASA)
                        .file(image("primera.png", (byte) 1))
                        .file(image("segunda.png", (byte) 2))
                        .param("pricePerNight", "110"))
                .andExpect(redirectedUrl(OWNER_PROPERTIES));
        Property property = onlyProperty(owner);
        List<String> originalPaths = List.copyOf(property.getImagePaths());
        Path replaced = localFile(originalPaths.get(0));
        Path retained = localFile(originalPaths.get(1));
        String edit = OWNER_PROPERTIES + "/" + property.getId() + "/editar";

        mvc.perform(form(edit, browser, "Vivienda con fotos nuevas", CASA)
                        .file(image("nueva.png", (byte) 3))
                        .param("imagePathsToRemove", originalPaths.get(0))
                        .param("pricePerNight", "115"))
                .andExpect(redirectedUrl(OWNER_PROPERTIES));
        reload();
        Property refreshed = onlyProperty(owner);
        List<String> revisedPaths = List.copyOf(refreshed.getImagePaths());
        assertThat(revisedPaths).hasSize(2).startsWith(originalPaths.get(1));
        assertThat(replaced).doesNotExist();
        assertThat(Files.readAllBytes(retained)).containsExactly((byte) 2);
        assertThat(Files.readAllBytes(localFile(revisedPaths.get(1)))).containsExactly((byte) 3);

        List<Path> filesBeforeRejectedEdit = uploadedFiles();
        mvc.perform(form(edit, browser, "Edición inválida", CASA)
                        .file(image("ignorada.png", (byte) 4))
                        .param("imagePathsToRemove", "/uploads/properties/otra.png")
                        .param("pricePerNight", "120"))
                .andExpect(redirectedUrl(edit))
                .andExpect(flash().attribute(ERROR, "Solo puedes eliminar imágenes de esta propiedad."));
        reload();
        assertThat(onlyProperty(owner).getImagePaths()).containsExactlyElementsOf(revisedPaths);
        assertThat(onlyProperty(owner).getPricePerNight()).isEqualByComparingTo("115.00");
        assertThat(uploadedFiles()).containsExactlyInAnyOrderElementsOf(filesBeforeRejectedEdit);
    }

    @Test
    void deletingAPropertyIsBlockedByAnActiveReservationAndCleansUpCancelledReferences() throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        Browser browser = browser(owner);
        User tenant = account(UserRole.INQUILINO);
        mvc.perform(form(PUBLISH, browser, "Vivienda a retirar", PISO)
                        .file(image("portada.png", (byte) 8))
                        .param("pricePerNight", "110"))
                .andExpect(redirectedUrl(OWNER_PROPERTIES));
        Property property = onlyProperty(owner);
        Long propertyId = property.getId();
        Path image = localFile(property.getImagePaths().get(0));
        RentalRequest request = rentals.saveAndFlush(
                openedRequest(property, null, tenant, LocalDate.now().plusDays(10)));
        Long requestId = request.getId();
        Payment payment = new Payment(request, Payment.Method.PAYPAL);
        payment.fail();
        Long paymentId = payments.saveAndFlush(payment).getId();
        Long notificationId = notifications.saveAndFlush(new UserNotification(
                tenant, request, UserNotification.Type.SOLICITUD_RECIBIDA, "Solicitud de prueba")).getId();
        wishlistService.addProperty(tenant, propertyId);
        String delete = OWNER_PROPERTIES + "/" + propertyId + "/borrar";

        mvc.perform(post(delete).session(browser.session())
                        .param(browser.csrf().getParameterName(), browser.csrf().getToken()))
                .andExpect(redirectedUrl(OWNER_PROPERTIES))
                .andExpect(flash().attribute(ERROR, "No se puede borrar un inmueble con solicitudes que no estén canceladas."));
        assertThat(properties.findById(propertyId)).isPresent();
        assertThat(image).exists();

        request.cancelBeforePayment();
        rentals.saveAndFlush(request);
        mvc.perform(post(delete).session(browser.session())
                        .param(browser.csrf().getParameterName(), browser.csrf().getToken()))
                .andExpect(redirectedUrl(OWNER_PROPERTIES))
                .andExpect(flash().attribute("mensaje", "El inmueble se ha borrado correctamente."));
        reload();
        assertThat(properties.findById(propertyId)).isEmpty();
        assertThat(rentals.findById(requestId)).isEmpty();
        assertThat(payments.findById(paymentId)).isEmpty();
        assertThat(notifications.findById(notificationId)).isEmpty();
        assertThat(wishlistService.getWishedPropertyIds(tenant)).isEmpty();
        assertThat(image).doesNotExist();
    }

    @Test
    void catalogRequiresOneAvailableRoomToMeetEveryFilter() throws Exception {
        User owner = account(UserRole.PROPIETARIO);
        User tenant = account(UserRole.INQUILINO);
        LocalDate checkIn = LocalDate.now().plusDays(12);
        Property available = property(owner, "Prado%_! disponible", HABITACION, BOTH, Set.of(WIFI, COCINA));
        available.addRoom("Norte", 2, new BigDecimal("39.00"));
        available.addRoom("Patio", 2, new BigDecimal("42.00"));
        propertyService.publish(available);
        rentals.save(openedRequest(available, available.getRooms().get(0), tenant, checkIn));
        Property unavailable = property(owner, "Prado%_! ocupado", HABITACION, DIRECT, Set.of(WIFI, COCINA));
        unavailable.addRoom("Ocupada", 2, new BigDecimal("40.00"));
        unavailable.addRoom("Cara", 2, new BigDecimal("65.00"));
        propertyService.publish(unavailable);
        rentals.save(openedRequest(unavailable, unavailable.getRooms().get(0), tenant, checkIn));
        Property split = property(owner, "Prado%_! capacidad insuficiente", HABITACION, BOTH, Set.of(WIFI, COCINA));
        split.addRoom("Barata", 1, new BigDecimal("40.00"));
        split.addRoom("Grande", 2, new BigDecimal("65.00"));
        propertyService.publish(split);
        Property onlyWifi = property(owner, "Prado%_! sin cocina", HABITACION, DIRECT, Set.of(WIFI));
        onlyWifi.addRoom("Norte", 2, new BigDecimal("42.00"));
        propertyService.publish(onlyWifi);
        Property requestOnly = property(owner, "Prado%_! solo solicitud", HABITACION, REQUEST, Set.of(WIFI, COCINA));
        requestOnly.addRoom("Norte", 2, new BigDecimal("42.00"));
        propertyService.publish(requestOnly);
        Property notLiteral = property(owner, "PradoAA! sin literal", HABITACION, BOTH, Set.of(WIFI, COCINA));
        notLiteral.addRoom("Norte", 2, new BigDecimal("42.00"));
        propertyService.publish(notLiteral);
        reload();

        mvc.perform(get("/")
                        .param("destino", "  Prado%_!  ")
                        .param("type", "HABITACION")
                        .param("bookingMode", "DIRECT")
                        .param("politicaCancelacion", "REEMBOLSABLE")
                        .param("complements", "WIFI", "COCINA")
                        .param("guests", "2")
                        .param("minPrice", "35")
                        .param("maxPrice", "45")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkIn.plusDays(2).toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("inmuebles", List.of(available)))
                .andExpect(content().string(containsString("Prado%_! disponible")));
    }

    @Test
    void publicationServiceEnforcesOfferAndRoleWithoutTheController() {
        User owner = account(UserRole.PROPIETARIO);
        User tenant = account(UserRole.INQUILINO);
        Property wholeWithRooms = property(owner, "Vivienda con cuartos", PISO, BOTH, Set.of());
        wholeWithRooms.addRoom("Norte", 1, new BigDecimal("28.00"));
        Property roomWithWholePrice = new Property(
                new Property.Details("Habitación con precio global",
                        new Property.Location("España", "Alicante", "03105", "Calle de prueba"),
                        HABITACION, new Property.Layout(2, 2, 1, 4), Set.of(), "Descripción"),
                new Property.Offer(HOME_PRICE, DIRECT, NO_REEMBOLSABLE), owner);
        roomWithWholePrice.addRoom("Norte", 1, new BigDecimal("28.00"));
        Property ownedByTenant = property(tenant, "Propiedad del inquilino", CASA, REQUEST, Set.of());

        assertThatThrownBy(() -> propertyService.publish(wholeWithRooms))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selecciona Habitación para ofertar habitaciones por separado.");
        assertThatThrownBy(() -> propertyService.publish(roomWithWholePrice))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Indica el precio por noche de cada habitación.");
        assertThatThrownBy(() -> propertyService.publish(ownedByTenant))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Solo un propietario puede publicar inmuebles.");
        assertThat(properties.findByOwnerId(owner.getId())).isEmpty();
        assertThat(properties.findByOwnerId(tenant.getId())).isEmpty();
    }

    private User account(UserRole role) {
        String email = "propiedad-" + UUID.randomUUID() + "@example.test";
        return users.save(new User("Cuenta", "De prueba", email, "600000001", "hash-fixture", role));
    }

    private Browser browser(User user) throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("usuarioLogueado", AuthenticatedUserSession.from(user));
        MvcResult home = mvc.perform(get("/").session(session)).andExpect(status().isOk()).andReturn();
        CsrfToken token = (CsrfToken) home.getRequest().getAttribute(CsrfToken.class.getName());
        return new Browser(session, token);
    }

    private static MockMultipartHttpServletRequestBuilder form(
            String url, Browser browser, String title, Property.PropertyType type) {
        return multipart(url)
                .session(browser.session())
                .param(browser.csrf().getParameterName(), browser.csrf().getToken())
                .param("title", title)
                .param("country", "España")
                .param("city", "Alicante")
                .param("postalCode", "03105")
                .param("address", "Calle de prueba")
                .param("type", type.name())
                .param("bedrooms", "2")
                .param("beds", "2")
                .param("bathrooms", "1")
                .param("guestCapacity", "4")
                .param("description", "Descripción de la oferta")
                .param("bookingMode", "BOTH")
                .param("politicaCancelacion", "REEMBOLSABLE");
    }

    private static MockMultipartHttpServletRequestBuilder rooms(
            MockMultipartHttpServletRequestBuilder request, RoomInput... roomInputs) {
        for (RoomInput room : roomInputs) {
            request.param("roomNames", room.name())
                    .param("roomCapacities", room.capacity())
                    .param("roomPrices", room.price());
        }
        return request;
    }

    private static RoomInput room(String name, String capacity, String price) {
        return new RoomInput(name, capacity, price);
    }

    private static Property property(User owner, String title, Property.PropertyType type,
            Property.BookingMode mode, Set<Property.Complement> complements) {
        return new Property(new Property.Details(title,
                new Property.Location("España", "Alicante", "03105", "Calle de prueba"),
                type, new Property.Layout(2, 2, 1, 4), complements, "Descripción de la oferta"),
                new Property.Offer(type == HABITACION ? null : HOME_PRICE, mode, REEMBOLSABLE), owner);
    }

    private static RentalRequest openedRequest(Property property, PropertyRoom room, User tenant, LocalDate checkIn) {
        BigDecimal unitPrice = room == null ? property.getPricePerNight() : room.getPricePerNight();
        RentalRequest request = new RentalRequest(
                property, room, tenant, new RentalRequest.Stay(checkIn, checkIn.plusDays(2), 1),
                unitPrice.multiply(BigDecimal.valueOf(2L)), false);
        request.startPaymentPeriod();
        return request;
    }

    private static MockMultipartFile image(String name, byte content) {
        return new MockMultipartFile("images", name, "image/png", new byte[] {content});
    }

    private static Path localFile(String imagePath) {
        return uploads.resolve("properties").resolve(Path.of(imagePath).getFileName());
    }

    private static List<Path> uploadedFiles() throws IOException {
        Path directory = uploads.resolve("properties");
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.toList();
        }
    }

    private Property onlyProperty(User owner) {
        List<Property> offers = properties.findByOwnerId(owner.getId());
        assertThat(offers).hasSize(1);
        return offers.get(0);
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private record Browser(MockHttpSession session, CsrfToken csrf) {
    }

    private record RoomInput(String name, String capacity, String price) {
    }
}
