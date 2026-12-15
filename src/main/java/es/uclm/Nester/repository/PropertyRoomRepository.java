package es.uclm.Nester.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.uclm.Nester.domain.PropertyRoom;

public interface PropertyRoomRepository
        extends JpaRepository<PropertyRoom, Long> {

    Optional<PropertyRoom> findByIdAndPropertyId(Long id, Long propertyId);
}
