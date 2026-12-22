package es.uclm.Nester.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.repository.PropertyRepository;

class PropertyServiceTest {

    @Test
    void shouldUpdatePropertyAndManageImagesIndividually() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);
        User owner = owner(1L, "owner@example.com");
        Property existing = property("Piso antiguo", "España", "Madrid", 2, 2, 1, 3, "80.00");
        ReflectionTestUtils.setField(existing.getOwner(), "id", 1L);
        ReflectionTestUtils.setField(
                existing, "politicaCancelacion", Property.PoliticaCancelacion.REEMBOLSABLE_90_PER);
        existing.addImagePath("/uploads/properties/cover.jpg");
        existing.addImagePath("/uploads/properties/room.jpg");
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        Property updated = new Property(
                "Piso actualizado", "España", "Toledo", "45001", "Calle 2",
                Property.PropertyType.CASA, 2, 3, 1, 3, Set.of(Property.Complement.WIFI),
                "Descripción actualizada", new BigDecimal("95.00"), owner,
                Property.BookingMode.BOTH, Property.PoliticaCancelacion.REEMBOLSABLE_90_PER);
        updated.addRoom("Habitación A", 2, new BigDecimal("45.00"));

        Property result = service.updateProperty(
                10L,
                owner,
                updated,
                List.of("/uploads/properties/cover.jpg"),
                List.of("/uploads/properties/new.jpg"));

        assertEquals("Piso actualizado", result.getTitle());
        assertEquals("Toledo", result.getCity());
        assertEquals(new BigDecimal("95.00"), result.getPricePerNight());
        assertEquals(Property.PoliticaCancelacion.REEMBOLSABLE_90_PER,
                result.getPoliticaCancelacion());
        assertEquals(Set.of(Property.Complement.WIFI), result.getComplements());
        assertEquals(1, result.getRooms().size());
        assertEquals(
                List.of("/uploads/properties/room.jpg", "/uploads/properties/new.jpg"),
                result.getImagePaths());
        verify(repository).save(existing);
    }

    @Test
    void shouldRejectRemovingAnImageThatDoesNotBelongToProperty() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);
        User owner = owner(1L, "owner@example.com");
        Property existing = ownedProperty("Piso", owner);
        existing.addImagePath("/uploads/properties/cover.jpg");
        when(repository.findById(10L)).thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateProperty(
                        10L,
                        owner,
                        ownedProperty("Piso editado", owner),
                        List.of("/uploads/properties/other.jpg"),
                        List.of()));

        assertEquals(List.of("/uploads/properties/cover.jpg"), existing.getImagePaths());
        verify(repository, never()).save(existing);
    }

    @Test
    void shouldRejectImageChangesThatExceedMaximumCount() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);
        User owner = owner(1L, "owner@example.com");
        Property existing = ownedProperty("Piso", owner);
        for (int index = 0; index < Property.MAX_IMAGES; index++) {
            existing.addImagePath("/uploads/properties/image-" + index + ".jpg");
        }
        when(repository.findById(10L)).thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateProperty(
                        10L,
                        owner,
                        ownedProperty("Piso editado", owner),
                        List.of(),
                        List.of("/uploads/properties/new.jpg")));

        assertEquals(Property.MAX_IMAGES, existing.getImagePaths().size());
        verify(repository, never()).save(existing);
    }

    @Test
    void shouldRejectUpdateWhenPropertyBelongsToAnotherOwner() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);
        User owner = owner(1L, "owner@example.com");
        User otherOwner = owner(2L, "other@example.com");
        Property existing = property("Piso", "España", "Madrid", 2, 2, 1, 3, "80.00");
        ReflectionTestUtils.setField(existing.getOwner(), "id", 1L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        Property updated = property("Cambiado", "España", "Madrid", 2, 2, 1, 3, "80.00");
        ReflectionTestUtils.setField(updated.getOwner(), "id", 2L);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateProperty(10L, otherOwner, updated));

        assertEquals("Piso", existing.getTitle());
        verify(repository, never()).save(existing);
    }

    @Test
    void shouldRejectUpdateWhenPropertyDoesNotExist() {
        PropertyRepository repository = mock(PropertyRepository.class);
        PropertyService service = new PropertyService(repository);
        User owner = owner(1L, "owner@example.com");
        when(repository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.updateProperty(10L, owner,
                        ownedProperty("Piso", owner)));

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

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

    private static User owner(Long id, String email) {
        User user = new User("Ana", "Demo", email, "612345678", "hash", UserRole.PROPIETARIO);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static Property ownedProperty(String title, User owner) {
        return new Property(
                title, "España", "Madrid", "28001", "Calle 1",
                Property.PropertyType.PISO, 2, 2, 1, 3, Set.of(),
                "Descripción válida", new BigDecimal("80.00"), owner,
                Property.BookingMode.REQUEST);
    }
}
