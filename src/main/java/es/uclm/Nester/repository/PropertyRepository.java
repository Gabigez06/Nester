package es.uclm.nester.repository;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.PropertySearchStay;
import es.uclm.nester.domain.RentalRequest;

public interface PropertyRepository extends JpaRepository<Property, Long>, PropertySearchRepository {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select property from Property property where property.id = :propertyId")
    Optional<Property> findByIdForUpdate(
            @Param("propertyId") Long propertyId);

    List<Property> findByOwnerId(Long ownerId);

    @Query("SELECT COUNT(r) > 0 FROM RentalRequest r WHERE r.room.id IN :roomIds")
    boolean hasRequestsForRooms(@Param("roomIds") Collection<Long> roomIds);

    default List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type) {
        return buscarAlojamiento(
                new Criteria(destino, type, EnumSet.allOf(Property.BookingMode.class), null,
                        EnumSet.allOf(Property.Complement.class), 0, PropertySearchStay.ANY),
                List.of(RentalRequest.Status.PENDIENTE_PAGO,
                        RentalRequest.Status.CONFIRMADA));
    }
}
