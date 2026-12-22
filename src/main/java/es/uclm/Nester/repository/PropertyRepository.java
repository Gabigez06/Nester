package es.uclm.Nester.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.RentalRequest;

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
              AND ((p.pricePerNight IS NOT NULL
                    AND (:minPrice IS NULL OR p.pricePerNight >= :minPrice)
                    AND (:maxPrice IS NULL OR p.pricePerNight <= :maxPrice)
                    AND (:guests IS NULL OR p.guestCapacity >= :guests)
                    AND (:checkIn IS NULL OR :checkOut IS NULL OR NOT EXISTS (
                        SELECT r.id FROM RentalRequest r
                        WHERE r.property.id = p.id
                          AND r.status IN :blockingStatuses
                          AND r.checkIn < :checkOut
                          AND r.checkOut > :checkIn
                    )))
                   OR (p.pricePerNight IS NULL AND EXISTS (
                        SELECT room.id FROM PropertyRoom room
                        WHERE room.property.id = p.id
                          AND (:minPrice IS NULL OR room.pricePerNight >= :minPrice)
                          AND (:maxPrice IS NULL OR room.pricePerNight <= :maxPrice)
                          AND (:guests IS NULL OR room.guestCapacity >= :guests)
                          AND (:checkIn IS NULL OR :checkOut IS NULL OR NOT EXISTS (
                              SELECT r.id FROM RentalRequest r
                              WHERE r.property.id = p.id
                                AND (r.room IS NULL OR r.room.id = room.id)
                                AND r.status IN :blockingStatuses
                                AND r.checkIn < :checkOut
                                AND r.checkOut > :checkIn
                          ))
                   )))
            """)
    List<Property> buscarAlojamiento(
            @Param("destino") String destino,
            @Param("type") Property.PropertyType type,
            @Param("bookingModes") Set<Property.BookingMode> bookingModes,
            @Param("politicaCancelacion")
                    Property.PoliticaCancelacion politicaCancelacion,
            @Param("complements") Set<Property.Complement> complements,
            @Param("complementCount") long complementCount,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("guests") Integer guests,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("blockingStatuses")
                    Collection<RentalRequest.Status> blockingStatuses);

    List<Property> findByOwnerId(Long ownerId);

    @Query("SELECT COUNT(r) > 0 FROM RentalRequest r WHERE r.room.id IN :roomIds")
    boolean hasRequestsForRooms(@Param("roomIds") Collection<Long> roomIds);

    default List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type) {
        return buscarAlojamiento(
                destino,
                type,
                EnumSet.allOf(Property.BookingMode.class),
                null,
                EnumSet.allOf(Property.Complement.class),
                0,
                null,
                null,
                null,
                null,
                null,
                List.of(RentalRequest.Status.PENDIENTE_PAGO,
                        RentalRequest.Status.CONFIRMADA));
    }
}
