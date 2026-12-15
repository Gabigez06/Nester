package es.uclm.Nester.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.PropertyRoom;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.RentalRequest.Status;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.repository.PropertyRepository;
import es.uclm.Nester.repository.PropertyRoomRepository;
import es.uclm.Nester.repository.RentalRequestRepository;
import es.uclm.Nester.web.dto.OccupiedPeriodResponse;

@Service
public class RentalRequestService {

    private final RentalRequestRepository rentalRequestRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyRoomRepository propertyRoomRepository;
    private final UserNotificationService userNotificationService;

    public RentalRequestService(
            RentalRequestRepository rentalRequestRepository,
            PropertyRepository propertyRepository,
            PropertyRoomRepository propertyRoomRepository,
            UserNotificationService userNotificationService) {
        this.rentalRequestRepository = rentalRequestRepository;
        this.propertyRepository = propertyRepository;
        this.propertyRoomRepository = propertyRoomRepository;
        this.userNotificationService = userNotificationService;
    }

    @Transactional 
    public RentalRequest requestRental(
            Long propertyId,
            Long roomId,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests) {

        if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
            throw new IllegalArgumentException(
                    "Solo un inquilino puede solicitar un alquiler.");
        }

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el inmueble."));

        PropertyRoom room = roomId == null
                ? null
                : propertyRoomRepository.findByIdAndPropertyId(roomId, propertyId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "La habitación no pertenece a este inmueble."));

        if (Objects.equals(property.getOwner().getId(), tenant.getId())) {
            throw new IllegalArgumentException(
                    "No puedes solicitar tu propio inmueble.");
        }

        if (checkIn == null || checkOut == null
                || checkIn.isBefore(LocalDate.now())
                || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException(
                    "Selecciona fechas válidas de entrada y salida.");
        }

        int guestCapacity = room == null
                ? property.getGuestCapacity()
                : room.getGuestCapacity();
        if (guests < 1 || guests > guestCapacity) {
            throw new IllegalArgumentException(
                    "El número de huéspedes supera la capacidad del inmueble.");
        }

        if (hasConflictingApprovedRequest(
                propertyId,
                roomId,
                checkIn,
                checkOut)) {
            throw new IllegalArgumentException(
                    room == null
                            ? "El inmueble o alguna de sus habitaciones ya está ocupado en esas fechas."
                            : "La habitación ya está ocupada en esas fechas.");
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal nightlyPrice = room == null
                ? property.getPricePerNight()
                : room.getPricePerNight();
        BigDecimal totalPrice = nightlyPrice
                .multiply(BigDecimal.valueOf(nights));

        RentalRequest request = new RentalRequest(
                property,
                room,
                tenant,
                checkIn,
                checkOut,
                guests,
                totalPrice);

        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyOwnerOfRequest(savedRequest);
        return savedRequest;
    }

    public List<OccupiedPeriodResponse> getOccupiedPeriods(Long propertyId) {
        return getOccupiedPeriods(propertyId, null);
    }

    public List<OccupiedPeriodResponse> getOccupiedPeriods(
            Long propertyId,
            Long roomId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new IllegalArgumentException("No se ha encontrado el inmueble.");
        }

        if (roomId != null
                && propertyRoomRepository.findByIdAndPropertyId(roomId, propertyId)
                        .isEmpty()) {
            throw new IllegalArgumentException(
                    "La habitación no pertenece a este inmueble.");
        }

        return rentalRequestRepository.findOccupiedRequests(
                        propertyId,
                        Status.APROBADA,
                        roomId)
                .stream()
                .map(request -> new OccupiedPeriodResponse(
                        request.getCheckIn(),
                        request.getCheckOut()))
                .toList();
    }

    public List<RentalRequest> getPendingRequestsForOwner(User owner) {
        if (owner == null || owner.getRole() != UserRole.PROPIETARIO) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede consultar estas solicitudes.");
        }

        return rentalRequestRepository
                .findByProperty_Owner_IdAndStatusOrderByRequestedAtDesc(
                        owner.getId(),
                        Status.PENDIENTE);
    }

    @Transactional
    public RentalRequest approveRental(Long requestId, User owner) {
        RentalRequest request = getPendingRequestForOwner(requestId, owner);

        if (hasConflictingApprovedRequest(
                request.getProperty().getId(),
                request.getRoom() == null ? null : request.getRoom().getId(),
                request.getCheckIn(),
                request.getCheckOut())) {
            throw new IllegalArgumentException(
                    request.getRoom() == null
                            ? "El inmueble o alguna de sus habitaciones ya está reservado en esas fechas."
                            : "La habitación ya está reservada en esas fechas.");
        }

        request.setStatus(Status.APROBADA);
        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyTenantOfDecision(savedRequest);

        return savedRequest;
    }

    private boolean hasConflictingApprovedRequest(
            Long propertyId,
            Long roomId,
            LocalDate checkIn,
            LocalDate checkOut) {
        return !rentalRequestRepository.findConflictingRequests(
                propertyId,
                Status.APROBADA,
                checkOut,
                checkIn,
                roomId).isEmpty();
    }

    @Transactional
    public RentalRequest rejectRental(Long requestId, User owner) {
        RentalRequest request = getPendingRequestForOwner(requestId, owner);
        request.setStatus(Status.RECHAZADA);

        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyTenantOfDecision(savedRequest);

        return savedRequest;
    }

    private RentalRequest getPendingRequestForOwner(
            Long requestId,
            User owner) {
        if (owner == null || owner.getRole() != UserRole.PROPIETARIO) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede gestionar solicitudes.");
        }

        RentalRequest request = rentalRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado la solicitud."));

        if (!Objects.equals(
                request.getProperty().getOwner().getId(),
                owner.getId())) {
            throw new IllegalArgumentException(
                    "Esta solicitud no pertenece a tus inmuebles.");
        }

        if (request.getStatus() != Status.PENDIENTE) {
            throw new IllegalArgumentException(
                    "La solicitud ya ha sido gestionada.");
        }

        return request;
    }

        public List<RentalRequest> getUpcomingReservationsForTenant(User tenant) {
    if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
        throw new IllegalArgumentException(
                "Solo un inquilino puede consultar sus reservas.");
    }

    return rentalRequestRepository
            .findByTenant_IdAndStatusAndCheckInAfterOrderByCheckInAsc(
                    tenant.getId(),
                    Status.APROBADA,
                    LocalDate.now());
}

@Transactional
public RentalRequest cancelRental(Long requestId, User tenant) {
    if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
        throw new IllegalArgumentException(
                "Solo un inquilino puede cancelar una reserva.");
    }

    RentalRequest request = rentalRequestRepository.findById(requestId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "No se ha encontrado la reserva."));

    if (!Objects.equals(request.getTenant().getId(), tenant.getId())) {
        throw new IllegalArgumentException(
                "Esta reserva no pertenece a tu cuenta.");
    }

    if (request.getStatus() != Status.APROBADA) {
        throw new IllegalArgumentException(
                "Solo se pueden cancelar reservas aprobadas.");
    }

    if (!request.getCheckIn().isAfter(LocalDate.now())) {
        throw new IllegalArgumentException(
                "Solo se puede cancelar antes del día de entrada.");
    }

    request.setStatus(Status.CANCELADA);
    RentalRequest savedRequest = rentalRequestRepository.save(request);
    userNotificationService.notifyOwnerOfCancellation(savedRequest);

    return savedRequest;

}
}
