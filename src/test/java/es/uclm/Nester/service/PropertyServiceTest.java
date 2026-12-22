package es.uclm.Nester.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.repository.PropertyRepository;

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
    void shouldEscapeLikeWildcardsInDestination() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        service.buscarAlojamiento("  10%_!  ", null);

        ArgumentCaptor<String> destination = ArgumentCaptor.forClass(String.class);
        verify(repository).buscarAlojamiento(
                destination.capture(),
                isNull(),
                anySet(),
                isNull(),
                anySet(),
                eq(0L),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                anyCollection());
        assertEquals("10!%!_!!", destination.getValue());
    }

    @Test
    void buscarAlojamientoShouldRejectCheckOutNotAfterCheckIn() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        LocalDate.of(2026, 12, 20),
                        LocalDate.of(2026, 12, 20),
                        null, null, null));
        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        LocalDate.of(2026, 12, 20),
                        LocalDate.of(2026, 12, 18),
                        null, null, null));

        verifyNoInteractions(repository);
    }

    @Test
    void buscarAlojamientoShouldIgnoreDateFilterWhenOnlyOneDatePresent() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        service.buscarAlojamiento(null, null, null, null, Set.of(),
                LocalDate.of(2026, 12, 20),
                null,
                null, null, null);

        verify(repository).buscarAlojamiento(
                isNull(), isNull(), anySet(), isNull(), anySet(), eq(0L),
                isNull(), isNull(), isNull(),
                isNull(), isNull(),
                anyCollection());
    }

    @Test
    void buscarAlojamientoShouldPassPriceGuestAndDateFilters() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        LocalDate checkIn = LocalDate.of(2026, 12, 20);
        LocalDate checkOut = LocalDate.of(2026, 12, 24);

        service.buscarAlojamiento(null, null, null, null, Set.of(),
                checkIn, checkOut,
                new BigDecimal("50.00"),
                new BigDecimal("150.00"),
                3);

        verify(repository).buscarAlojamiento(
                isNull(), isNull(), anySet(), isNull(), anySet(), eq(0L),
                eq(new BigDecimal("50.00")),
                eq(new BigDecimal("150.00")),
                eq(3),
                eq(checkIn),
                eq(checkOut),
                anyCollection());
    }

    @Test
    void buscarAlojamientoShouldRejectNegativePrices() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        null, null,
                        new BigDecimal("-1"), null, null));
        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        null, null,
                        null, new BigDecimal("-1"), null));

        verifyNoInteractions(repository);
    }

    @Test
    void buscarAlojamientoShouldRejectMinPriceGreaterThanMax() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        null, null,
                        new BigDecimal("200.00"),
                        new BigDecimal("100.00"),
                        null));

        verifyNoInteractions(repository);
    }

    @Test
    void buscarAlojamientoShouldRejectNonPositiveGuests() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);

        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        null, null, null, null, 0));
        assertThrows(IllegalArgumentException.class, () ->
                service.buscarAlojamiento(null, null, null, null, Set.of(),
                        null, null, null, null, -1));

        verifyNoInteractions(repository);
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