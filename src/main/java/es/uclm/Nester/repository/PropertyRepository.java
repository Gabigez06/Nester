package es.uclm.Nester.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.Nester.domain.Property;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select property from Property property where property.id = :propertyId")
    Optional<Property> findByIdForUpdate(
            @Param("propertyId") Long propertyId);

    @Query("""
            SELECT p FROM Property p
            WHERE (:destino IS NULL
                    OR LOWER(p.city) LIKE LOWER(CONCAT('%', :destino, '%')) ESCAPE '!'
                    OR LOWER(p.country) LIKE LOWER(CONCAT('%', :destino, '%')) ESCAPE '!'
                    OR LOWER(p.title) LIKE LOWER(CONCAT('%', :destino, '%')) ESCAPE '!')
              AND (:type IS NULL OR p.type = :type)
              AND p.bookingMode IN :bookingModes
              AND (:politicaCancelacion IS NULL
                    OR p.politicaCancelacion = :politicaCancelacion)
              AND (:complementCount = 0 OR
                    (SELECT COUNT(c)
                     FROM Property p2 JOIN p2.complements c
                     WHERE p2.id = p.id AND c IN :complements) = :complementCount)
            """)
    List<Property> buscarAlojamiento(
            @Param("destino") String destino,
            @Param("type") Property.PropertyType type,
            @Param("bookingModes") Set<Property.BookingMode> bookingModes,
            @Param("politicaCancelacion")
                    Property.PoliticaCancelacion politicaCancelacion,
            @Param("complements") Set<Property.Complement> complements,
            @Param("complementCount") long complementCount);

    List<Property> findByOwnerId(Long ownerId);

    default List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type) {
        return buscarAlojamiento(
                destino,
                type,
                java.util.EnumSet.allOf(Property.BookingMode.class),
                null,
                java.util.EnumSet.allOf(Property.Complement.class),
                0);
    }
}
