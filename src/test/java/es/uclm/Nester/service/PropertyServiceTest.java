package es.uclm.Nester.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import es.uclm.Nester.repository.PropertyRepository;
import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;

class PropertyServiceTest {

    @Test
    void shouldRejectNullProperty() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.publish(null));

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectBlankPropertyFieldsAndNonPositiveNumbers() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("   ", "España", "Madrid", 2, 2, 1, 2, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", " ", 2, 2, 1, 2, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 1, 2, "25.00", " ", "Calle 1", "Descripción válida")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 1, 2, "25.00", "28001", " ", "Descripción válida")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 1, 2, "25.00", "28001", "Calle 1", " ")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", " ", "Madrid", 2, 2, 1, 2, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 0, 1, 2, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 0, 2, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 1, 0, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 0, 2, 1, 2, "25.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 1, 2, "-1.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.publish(property("Piso", "España", "Madrid", 2, 2, 1, 2, "0.00")));

        verifyNoInteractions(repository);
    }

    @Test
    void shouldTrimTextFieldsBeforeSavingProperty() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);
        Property property = property(
                "  Piso luminoso  ",
                "  España  ",
                "  Madrid  ",
                2,
                2,
                1,
                2,
                "25.00",
                " 28001 ",
                " Calle 1 ",
                " Descripción válida ");

        service.publish(property);

        assertEquals("Piso luminoso", property.getTitle());
        assertEquals("España", property.getCountry());
        assertEquals("Madrid", property.getCity());
        assertEquals("28001", property.getPostalCode());
        assertEquals("Calle 1", property.getAddress());
        assertEquals("Descripción válida", property.getDescription());
        verify(repository).save(property);
    }

    @Test
    void shouldEscapeLikeWildcardsInDestination() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        service.buscarAlojamiento("  10%_!  ", null);

        ArgumentCaptor<String> destination = ArgumentCaptor.forClass(String.class);
        verify(repository).buscarAlojamiento(
                destination.capture(),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.eq(0L));
        assertEquals("10!%!_!!", destination.getValue());
    }

    private static Property property(
            String title,
            String country,
            String city,
            int bedrooms,
            int beds,
            int bathrooms,
            int capacity,
            String price) {
        return property(title, country, city, bedrooms, beds, bathrooms, capacity, price,
                "28001", "Calle 1", "Descripción válida");
    }

    private static Property property(
            String title,
            String country,
            String city,
            int bedrooms,
            int beds,
            int bathrooms,
            int capacity,
            String price,
            String postalCode,
            String address,
            String description) {
        User owner = new User("Ana", "Demo", "ana@example.com", "612345678", "hash", UserRole.PROPIETARIO);
        return new Property(
                title,
                country,
                city,
                postalCode,
                address,
                Property.PropertyType.PISO,
                bedrooms,
                beds,
                bathrooms,
                capacity,
                Set.of(),
                description,
                new BigDecimal(price),
                owner,
                Property.BookingMode.REQUEST);
    }
}
