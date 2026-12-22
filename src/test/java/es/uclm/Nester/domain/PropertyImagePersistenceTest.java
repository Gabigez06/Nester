package es.uclm.Nester.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PropertyImagePersistenceTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldPersistPropertyImagePathsInOrder() {
        User owner = new User(
                "Propietario",
                "Prueba",
                "image-owner-" + UUID.randomUUID() + "@example.com",
                "612345678",
                "hash",
                User.UserRole.PROPIETARIO);
        entityManager.persist(owner);

        Property property = new Property(
                "Piso con imágenes",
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

        List<String> expectedPaths = List.of(
                "/uploads/properties/primera.jpg",
                "/uploads/properties/segunda.png");
        expectedPaths.forEach(property::addImagePath);

        entityManager.persist(property);
        entityManager.flush();

        Long propertyId = property.getId();
        entityManager.clear();

        Property loadedProperty = entityManager.find(Property.class, propertyId);

        assertEquals(expectedPaths, loadedProperty.getImagePaths());
    }
}