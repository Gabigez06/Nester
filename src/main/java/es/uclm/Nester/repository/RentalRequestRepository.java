package es.uclm.nester.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.RentalRequest.Status;

public interface RentalRequestRepository
        extends JpaRepository<RentalRequest, Long> {

    List<RentalRequest> findByProperty_Id(Long propertyId);

    @Query("""
            SELECT r FROM RentalRequest r
            WHERE r.property.id = :propertyId
              AND r.status = :status
              AND r.checkIn < :requestedCheckOut
              AND r.checkOut > :requestedCheckIn
              AND (:roomId IS NULL OR r.room IS NULL OR r.room.id = :roomId)
              AND (:excludeRequestId IS NULL OR r.id <> :excludeRequestId)
            """)
    List<RentalRequest> findConflictingRequests(
            @Param("propertyId") Long propertyId,
            @Param("status") Status status,
            @Param("requestedCheckOut") LocalDate requestedCheckOut,
            @Param("requestedCheckIn") LocalDate requestedCheckIn,
            @Param("roomId") Long roomId,
            @Param("excludeRequestId") Long excludeRequestId);

    @Query("""
            SELECT r FROM RentalRequest r
            WHERE r.property.id = :propertyId
              AND r.status = :status
              AND (:roomId IS NULL OR r.room IS NULL OR r.room.id = :roomId)
            """)
    List<RentalRequest> findOccupiedRequests(
            @Param("propertyId") Long propertyId,
            @Param("status") Status status,
            @Param("roomId") Long roomId);

    List<RentalRequest> findByProperty_Owner_IdOrderByRequestedAtDesc(
            Long ownerId);

    List<RentalRequest> findByTenant_IdAndStatusInAndCheckInAfterOrderByCheckInAsc(
            Long tenantId,
            Collection<Status> statuses,
            LocalDate checkIn);

    List<RentalRequest> findByStatusAndPaymentDeadlineLessThanEqual(
            Status status,
            LocalDateTime paymentDeadline);

    @Query("""
            SELECT COUNT(r) FROM RentalRequest r
            WHERE r.property.id = :propertyId
              AND r.tenant.id = :tenantId
              AND ((:roomId IS NULL AND r.room IS NULL) OR r.room.id = :roomId)
              AND r.status IN :statuses
              AND r.checkIn < :requestedCheckOut
              AND r.checkOut > :requestedCheckIn
            """)
    long countActiveRequests(
            @Param("propertyId") Long propertyId,
            @Param("tenantId") Long tenantId,
            @Param("roomId") Long roomId,
            @Param("statuses") Collection<Status> statuses,
            @Param("requestedCheckOut") LocalDate requestedCheckOut,
            @Param("requestedCheckIn") LocalDate requestedCheckIn);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from RentalRequest request where request.id = :requestId")
    Optional<RentalRequest> findByIdForUpdate(
            @Param("requestId") Long requestId);
}
