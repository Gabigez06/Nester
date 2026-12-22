package es.uclm.nester.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import java.math.BigDecimal;
import java.util.Set;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.config.AuthenticatedUserSession;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.UserRepository;
import es.uclm.nester.repository.WishlistRepository;
import es.uclm.nester.service.WishlistService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WishlistIntegrationTest {

    private static final String WISHLIST = "/lista-deseos";
    private static final String ADD = WISHLIST + "/{propertyId}/agregar";
    private static final String REMOVE = WISHLIST + "/{propertyId}/quitar";
    private static final String SAVED = "Alojamiento añadido a tu lista de deseos.";
    private static final String REMOVED = "Alojamiento eliminado de tu lista de deseos.";
    private static final String PROPERTY_NOT_FOUND = "No se ha encontrado el inmueble.";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private WishlistController controller;

    @Autowired
    private UserRepository users;

    @Autowired
    private PropertyRepository properties;

    @Autowired
    private WishlistRepository wishlists;

    @Autowired
    private WishlistService wishlistService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savingAndRemovingAnAccommodationOnlyChangesTheSignedInTenantsList() throws Exception {
        User tenant = saveUser("inquilino", UserRole.INQUILINO);
        User otherTenant = saveUser("otro-inquilino", UserRole.INQUILINO);
        Property property = saveProperty();
        MockHttpSession tenantSession = sessionFor(tenant);
        MockHttpSession otherSession = sessionFor(otherTenant);

        mvc.perform(wishlistPost(ADD, property.getId(), tenantSession))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("success", SAVED));
        mvc.perform(wishlistPost(ADD, property.getId(), tenantSession).param("origen", "deseos"))
                .andExpect(redirectedUrl(WISHLIST))
                .andExpect(flash().attribute("success", SAVED));
        reloadPersistedState();
        assertThat(wishlistService.getWishedPropertyIds(tenant)).containsExactly(property.getId());

        mvc.perform(get(WISHLIST).session(tenantSession))
                .andExpect(status().isOk())
                .andExpect(view().name("lista-deseos"))
                .andExpect(model().attribute("inmuebles", Set.of(property)));
        mvc.perform(get(WISHLIST).session(otherSession))
                .andExpect(status().isOk())
                .andExpect(model().attribute("inmuebles", Set.of()));

        mvc.perform(wishlistPost(ADD, property.getId(), otherSession))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("success", SAVED));
        mvc.perform(wishlistPost(REMOVE, property.getId(), tenantSession).param("origen", "deseos"))
                .andExpect(redirectedUrl(WISHLIST))
                .andExpect(flash().attribute("success", REMOVED));

        reloadPersistedState();
        assertThat(wishlistService.getWishedPropertyIds(tenant)).isEmpty();
        assertThat(wishlistService.getWishedPropertyIds(otherTenant)).containsExactly(property.getId());
    }

    @Test
    void unknownAccommodationReportsAnErrorWithoutChangingSavedProperties() throws Exception {
        User tenant = saveUser("inquilino", UserRole.INQUILINO);
        Property savedProperty = saveProperty();
        MockHttpSession session = sessionFor(tenant);
        wishlistService.addProperty(tenant, savedProperty.getId());

        mvc.perform(wishlistPost(ADD, Long.MAX_VALUE, session))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", PROPERTY_NOT_FOUND));
        mvc.perform(wishlistPost(REMOVE, Long.MAX_VALUE, session).param("origen", "deseos"))
                .andExpect(redirectedUrl(WISHLIST))
                .andExpect(flash().attribute("error", PROPERTY_NOT_FOUND));

        assertThat(wishlistService.getWishedPropertyIds(tenant)).containsExactly(savedProperty.getId());
    }

    @Test
    void removingAnAccommodationBeforeCreatingAListReportsAnError() throws Exception {
        User tenant = saveUser("inquilino", UserRole.INQUILINO);
        Property property = saveProperty();

        mvc.perform(wishlistPost(REMOVE, property.getId(), sessionFor(tenant)))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "El usuario no tiene lista de deseos."));

        assertThat(wishlists.findByUserId(tenant.getId())).isEmpty();
    }

    @Test
    void securityDeniesAnonymousVisitorsAndOwnersAccessToWishlists() throws Exception {
        Property property = saveProperty();
        MockHttpSession guest = new MockHttpSession();
        MockHttpSession owner = sessionFor(property.getOwner());

        mvc.perform(get(WISHLIST).session(guest))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
        mvc.perform(get(WISHLIST).session(owner)).andExpect(status().isForbidden());

        for (String action : Set.of(ADD, REMOVE)) {
            mvc.perform(wishlistPost(action, property.getId(), guest))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", endsWith("/login")));
            mvc.perform(wishlistPost(action, property.getId(), owner))
                    .andExpect(status().isForbidden());
        }

        assertThat(wishlists.findByUserId(property.getOwner().getId())).isEmpty();
    }

    @Test
    void controllerRejectsAnonymousVisitorsAndOwnersIndependentlyOfSecurityFilters() throws Exception {
        Property property = saveProperty();
        MockMvc controllerMvc = standaloneSetup(controller).build();
        MockHttpSession owner = sessionFor(property.getOwner());

        controllerMvc.perform(get(WISHLIST)).andExpect(redirectedUrl("/login"));
        controllerMvc.perform(get(WISHLIST).session(owner)).andExpect(redirectedUrl("/"));
        for (String action : Set.of(ADD, REMOVE)) {
            controllerMvc.perform(post(action, property.getId()))
                    .andExpect(redirectedUrl("/login"));
            controllerMvc.perform(post(action, property.getId()).session(owner))
                    .andExpect(redirectedUrl("/"));
        }
    }

    @Test
    void wishlistServiceValidatesTheTenantAndProperty() {
        User tenant = saveUser("inquilino", UserRole.INQUILINO);
        User owner = saveUser("propietario", UserRole.PROPIETARIO);

        assertThatThrownBy(() -> wishlistService.getOrCreateForUser(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El usuario es obligatorio.");
        assertThatThrownBy(() -> wishlistService.getOrCreateForUser(owner))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Solo un inquilino puede tener lista de deseos.");
        assertThatThrownBy(() -> wishlistService.addProperty(tenant, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El inmueble es obligatorio.");
        assertThatThrownBy(() -> wishlistService.removeProperty(tenant, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El inmueble es obligatorio.");
        assertThat(wishlistService.getWishedPropertyIds(null)).isEmpty();
        assertThat(wishlistService.getWishedPropertyIds(owner)).isEmpty();
        assertThat(wishlists.findByUserId(tenant.getId())).isEmpty();
    }

    @Test
    void initializingAWishlistReusesTheTenantsListAndProtectsItsContents() {
        User tenant = saveUser("inquilino", UserRole.INQUILINO);
        var original = wishlistService.getOrCreateForUser(tenant);

        reloadPersistedState();
        var wishlist = wishlistService.getOrCreateForUser(tenant);
        Set<Property> savedProperties = wishlist.getProperties();

        assertThat(wishlist.getId()).isEqualTo(original.getId());
        assertThat(wishlist.getUser().getId()).isEqualTo(tenant.getId());
        assertThatThrownBy(savedProperties::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> wishlist.addProperty(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El inmueble es obligatorio.");
        assertThatThrownBy(() -> wishlist.removeProperty(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El inmueble es obligatorio.");
        assertThat(savedProperties).isEmpty();
    }

    private MockHttpServletRequestBuilder wishlistPost(
            String action, Long propertyId, MockHttpSession session) throws Exception {
        var response = mvc.perform(get("/").session(session)).andExpect(status().isOk()).andReturn();
        CsrfToken token = (CsrfToken) response.getRequest().getAttribute(CsrfToken.class.getName());
        return post(action, propertyId).session(session).param(token.getParameterName(), token.getToken());
    }

    private User saveUser(String name, UserRole role) {
        return users.save(new User(name, "Prueba", name + "@example.test", "600000001", "hash", role));
    }

    private Property saveProperty() {
        User owner = saveUser("propietario", UserRole.PROPIETARIO);
        return properties.save(new Property(
                new Property.Details("Piso guardado",
                        new Property.Location("España", "Madrid", "28001", "Calle de prueba 1"),
                        Property.PropertyType.PISO, new Property.Layout(2, 2, 1, 2),
                        Set.of(), "Descripción de prueba"),
                new Property.Offer(new BigDecimal("100.00"), Property.BookingMode.BOTH),
                owner));
    }

    private static MockHttpSession sessionFor(User user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("usuarioLogueado", AuthenticatedUserSession.from(user));
        return session;
    }

    private void reloadPersistedState() {
        entityManager.flush();
        entityManager.clear();
    }
}
