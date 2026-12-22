package es.uclm.nester.repository;

import java.util.Collection;
import java.util.List;

import jakarta.persistence.EntityManager;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.PropertySearchStay;
import es.uclm.nester.domain.RentalRequest;

class PropertySearchRepositoryImpl implements PropertySearchRepository {

    private static final String SEARCH_QUERY = """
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
            """;

    private final EntityManager entityManager;

    PropertySearchRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Property> buscarAlojamiento(Criteria criteria, Collection<RentalRequest.Status> blockingStatuses) {
        PropertySearchStay stay = criteria.stay();
        return entityManager.createQuery(SEARCH_QUERY, Property.class)
                .setParameter("destino", criteria.destino())
                .setParameter("type", criteria.type())
                .setParameter("bookingModes", criteria.bookingModes())
                .setParameter("politicaCancelacion", criteria.politicaCancelacion())
                .setParameter("complements", criteria.complements())
                .setParameter("complementCount", criteria.complementCount())
                .setParameter("minPrice", stay.minPrice())
                .setParameter("maxPrice", stay.maxPrice())
                .setParameter("guests", stay.guests())
                .setParameter("checkIn", stay.checkIn())
                .setParameter("checkOut", stay.checkOut())
                .setParameter("blockingStatuses", blockingStatuses)
                .getResultList();
    }
}
