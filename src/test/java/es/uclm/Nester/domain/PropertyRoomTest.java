package es.uclm.Nester.domain;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PropertyRoomTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void removeRoomWorksWithAnotherInstanceOfThePersistedRoom() {
        User owner = new User(
                "Propietario",
                "Prueba",
                "room-owner-" + UUID.randomUUID() + "@example.com",
                "612345678",
                "hash",
                User.UserRole.PROPIETARIO);
        entityManager.persist(owner);

        Property property = new Property(
                "Piso de prueba",
                "España",
                "Madrid",
                "28001",
                "Calle de prueba 1",
                Property.PropertyType.PISO,
                1,
                1,
                1,
                2,
                Set.of(),
                "Descripción de prueba",
                new BigDecimal("50.00"),
                owner,
                Property.BookingMode.REQUEST);

        property.addRoom("Habitación", 2, new BigDecimal("50.00"));
        entityManager.persist(property);
        entityManager.flush();

        Long propertyId = property.getId();
        Long roomId = property.getRooms().get(0).getId();

        entityManager.clear();

        PropertyRoom detachedRoom = entityManager.find(PropertyRoom.class, roomId);
        entityManager.detach(detachedRoom);

        Property loadedProperty = entityManager.find(Property.class, propertyId);
        PropertyRoom roomInProperty = loadedProperty.getRooms().get(0);

        assertNotSame(roomInProperty, detachedRoom);
        assertTrue(loadedProperty.removeRoom(detachedRoom));
        assertTrue(loadedProperty.getRooms().isEmpty());
    }
}