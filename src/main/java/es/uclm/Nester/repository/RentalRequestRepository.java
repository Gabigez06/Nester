package es.uclm.Nester.repository;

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

import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.RentalRequest.Status;

public interface RentalRequestRepository
        extends JpaRepository<RentalRequest, Long> {

    List<RentalRequest> findByPropertyIdAndStatus(
            Long propertyId,
            Status status);

    List<RentalRequest> findByPropertyIdAndStatusIn(
            Long propertyId,
            Collection<Status> statuses);

    List<RentalRequest> findByPropertyIdAndStatusAndCheckInBeforeAndCheckOutAfter(
            Long propertyId,
            Status status,
            LocalDate requestedCheckOut,
            LocalDate requestedCheckIn);

    List<RentalRequest> findByPropertyIdAndStatusInAndCheckInBeforeAndCheckOutAfter(
            Long propertyId,
            Collection<Status> statuses,
            LocalDate requestedCheckOut,
            LocalDate requestedCheckIn);

    List<RentalRequest> findByProperty_Owner_IdAndStatusOrderByRequestedAtDesc(
            Long ownerId,
            Status status);

    List<RentalRequest> findByProperty_Owner_IdOrderByRequestedAtDesc(
            Long ownerId);

    List<RentalRequest> findByTenant_IdAndStatusAndCheckInAfterOrderByCheckInAsc(
        Long tenantId,
        Status status,
        LocalDate checkIn);

    List<RentalRequest> findByTenant_IdAndStatusInAndCheckInAfterOrderByCheckInAsc(
            Long tenantId,
            Collection<Status> statuses,
            LocalDate checkIn);

    List<RentalRequest> findByStatusAndPaymentDeadlineLessThanEqual(
            Status status,
            LocalDateTime paymentDeadline);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from RentalRequest request where request.id = :requestId")
    Optional<RentalRequest> findByIdForUpdate(
            @Param("requestId") Long requestId);
}
