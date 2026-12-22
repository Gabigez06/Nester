package es.uclm.nester.repository;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.RentalRequest;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select property from Property property where property.id = :propertyId")
    Optional<Property> findByIdForUpdate(
            @Param("propertyId") Long propertyId);

    @Query("""
            SELECT p FROM Property p
            WHERE (:#{#query.destination.text} IS NULL
                    OR LOWER(p.city) LIKE LOWER(CONCAT('%', :#{#query.destination.text}, '%')) ESCAPE '!'
                    OR LOWER(p.country) LIKE LOWER(CONCAT('%', :#{#query.destination.text}, '%')) ESCAPE '!'
                    OR LOWER(p.title) LIKE LOWER(CONCAT('%', :#{#query.destination.text}, '%')) ESCAPE '!')
              AND (:#{#query.destination.type} IS NULL OR p.type = :#{#query.destination.type})
              AND p.bookingMode IN :#{#query.destination.bookingModes}
              AND (:#{#query.features.cancellationPolicy} IS NULL
                    OR p.politicaCancelacion = :#{#query.features.cancellationPolicy})
              AND (:#{#query.features.complementCount} = 0 OR
                    (SELECT COUNT(c)
                     FROM Property p2 JOIN p2.complements c
                     WHERE p2.id = p.id AND c IN :#{#query.features.complements})
                    = :#{#query.features.complementCount})
              AND (:#{#query.priceAndGuests.minPrice} IS NULL
                    OR p.pricePerNight >= :#{#query.priceAndGuests.minPrice})
              AND (:#{#query.priceAndGuests.maxPrice} IS NULL
                    OR p.pricePerNight <= :#{#query.priceAndGuests.maxPrice})
              AND (:#{#query.priceAndGuests.guests} IS NULL
                    OR p.guestCapacity >= :#{#query.priceAndGuests.guests})
              AND (:#{#query.availability.checkIn} IS NULL
                    OR :#{#query.availability.checkOut} IS NULL OR NOT EXISTS (
                    SELECT r FROM RentalRequest r
                    WHERE r.property.id = p.id
                      AND r.status IN :#{#query.availability.blockingStatuses}
                      AND r.checkIn < :#{#query.availability.checkOut}
                      AND r.checkOut > :#{#query.availability.checkIn}
              ))
            """)
    List<Property> buscarAlojamiento(@Param("query") PropertySearchQuery query);

    List<Property> findByOwnerId(Long ownerId);

    default List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type) {
        return buscarAlojamiento(new PropertySearchQuery(
                new PropertySearchQuery.Destination(
                        destino, type, EnumSet.allOf(Property.BookingMode.class)),
                new PropertySearchQuery.Features(null, EnumSet.allOf(Property.Complement.class), 0),
                new PropertySearchQuery.PriceAndGuests(null, null, null),
                new PropertySearchQuery.Availability(
                        null,
                        null,
                        List.of(RentalRequest.Status.PENDIENTE_PAGO,
                                RentalRequest.Status.CONFIRMADA))));
    }
}
