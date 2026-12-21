package es.uclm.Nester.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.PropertyRoom;
import es.uclm.Nester.domain.Payment;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.RentalRequest.Status;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.repository.PaymentRepository;
import es.uclm.Nester.repository.PropertyRepository;
import es.uclm.Nester.repository.PropertyRoomRepository;
import es.uclm.Nester.repository.RentalRequestRepository;
import es.uclm.Nester.web.dto.OccupiedPeriodResponse;

@Service
public class RentalRequestService {

    private static final List<Status> STATUSES_BLOCKING_DATES = List.of(
            Status.PENDIENTE_PAGO,
            Status.CONFIRMADA);

    private final RentalRequestRepository rentalRequestRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyRoomRepository propertyRoomRepository;
    private final PaymentRepository paymentRepository;
    private final UserNotificationService userNotificationService;

    public RentalRequestService(
            RentalRequestRepository rentalRequestRepository,
            PropertyRepository propertyRepository,
            PropertyRoomRepository propertyRoomRepository,
            PaymentRepository paymentRepository,
            UserNotificationService userNotificationService) {
        this.rentalRequestRepository = rentalRequestRepository;
        this.propertyRepository = propertyRepository;
        this.propertyRoomRepository = propertyRoomRepository;
        this.paymentRepository = paymentRepository;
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

        if (rentalRequestRepository
                .existsByProperty_IdAndTenant_IdAndStatusAndCheckInLessThanAndCheckOutGreaterThan(
                        propertyId,
                        tenant.getId(),
                        Status.SOLICITADA,
                        checkOut,
                        checkIn)) {
            throw new IllegalArgumentException(
                    "Ya tienes una solicitud pendiente para este inmueble en esas fechas.");
        }

        int guestCapacity = room == null
                ? property.getGuestCapacity()
                : room.getGuestCapacity();
        if (guests < 1 || guests > guestCapacity) {
            throw new IllegalArgumentException(
                    "El número de huéspedes supera la capacidad del inmueble.");
        }

        if (hasConflictingRequest(propertyId, roomId, checkIn, checkOut)) {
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

        if (property.getBookingMode() == Property.BookingMode.DIRECT) {
            request.startPaymentPeriod();
        }

        RentalRequest savedRequest = rentalRequestRepository.save(request);
        if (savedRequest.getStatus() == Status.SOLICITADA) {
            userNotificationService.notifyOwnerOfRequest(savedRequest);
        }
        return savedRequest;
    }

    @Transactional
    public RentalRequest reserveImmediately(
            Long propertyId,
            Long roomId,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests) {

        if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
            throw new IllegalArgumentException(
                    "Solo un inquilino puede reservar un inmueble.");
        }

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el inmueble."));

        PropertyRoom room = roomId == null
                ? null
                : propertyRoomRepository.findByIdAndPropertyId(roomId, propertyId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "La habitación no pertenece a este inmueble."));

        if (!property.isImmediateReservationAllowed()) {
            throw new IllegalArgumentException(
                    "Este inmueble no permite reserva inmediata.");
        }

        if (Objects.equals(property.getOwner().getId(), tenant.getId())) {
            throw new IllegalArgumentException(
                    "No puedes reservar tu propio inmueble.");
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

        if (hasConflictingRequest(propertyId, roomId, checkIn, checkOut)) {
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

        RentalRequest reservation = new RentalRequest(
                property,
                room,
                tenant,
                checkIn,
                checkOut,
                guests,
                totalPrice);

        reservation.startPaymentPeriod();

        return rentalRequestRepository.save(reservation);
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

        return STATUSES_BLOCKING_DATES.stream()
                .flatMap(status -> rentalRequestRepository.findOccupiedRequests(
                        propertyId,
                        status,
                        roomId).stream())
                .map(request -> new OccupiedPeriodResponse(
                        request.getCheckIn(),
                        request.getCheckOut()))
                .toList();
    }

    public List<RentalRequest> getRequestsForOwner(User owner) {
        if (owner == null || owner.getRole() != UserRole.PROPIETARIO) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede consultar estas solicitudes.");
        }

        return rentalRequestRepository
                .findByProperty_Owner_IdOrderByRequestedAtDesc(owner.getId());
    }

    @Transactional
    public RentalRequest approveRental(Long requestId, User owner) {
        RentalRequest request = getPendingRequestForOwner(requestId, owner);

        if (hasConflictingRequest(
                request.getProperty().getId(),
                request.getRoom() == null ? null : request.getRoom().getId(),
                request.getCheckIn(),
                request.getCheckOut())) {
            throw new IllegalArgumentException(
                    request.getRoom() == null
                            ? "El inmueble o alguna de sus habitaciones ya está reservado en esas fechas."
                            : "La habitación ya está reservada en esas fechas.");
        }

        request.startPaymentPeriod();
        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyTenantOfDecision(savedRequest);

        return savedRequest;
    }

    private boolean hasConflictingRequest(
            Long propertyId,
            Long roomId,
            LocalDate checkIn,
            LocalDate checkOut) {
        return STATUSES_BLOCKING_DATES.stream().anyMatch(status ->
                !rentalRequestRepository.findConflictingRequests(
                        propertyId,
                        status,
                        checkOut,
                        checkIn,
                        roomId).isEmpty());
    }

    @Transactional
    public RentalRequest rejectRental(Long requestId, User owner) {
        RentalRequest request = getPendingRequestForOwner(requestId, owner);
        request.reject();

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

        RentalRequest request = rentalRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado la solicitud."));

        if (!Objects.equals(
                request.getProperty().getOwner().getId(),
                owner.getId())) {
            throw new IllegalArgumentException(
                    "Esta solicitud no pertenece a tus inmuebles.");
        }

        if (request.getStatus() != Status.SOLICITADA) {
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
                .findByTenant_IdAndStatusInAndCheckInAfterOrderByCheckInAsc(
                        tenant.getId(),
                        List.of(
                                Status.SOLICITADA,
                                Status.PENDIENTE_PAGO,
                                Status.CONFIRMADA),
                        LocalDate.now());
    }

@Transactional
public RentalRequest cancelRental(Long requestId, User tenant) {
    if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
        throw new IllegalArgumentException(
                "Solo un inquilino puede cancelar una reserva.");
    }

    RentalRequest request = rentalRequestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "No se ha encontrado la reserva."));

    if (!Objects.equals(request.getTenant().getId(), tenant.getId())) {
        throw new IllegalArgumentException(
                "Esta reserva no pertenece a tu cuenta.");
    }

    Status requestStatus = request.getStatus();
    if (requestStatus != Status.SOLICITADA
                && requestStatus != Status.PENDIENTE_PAGO
                && requestStatus != Status.CONFIRMADA) {
            throw new IllegalArgumentException(
                    "Solo se pueden cancelar solicitudes pendientes o reservas confirmadas.");
        }

    if (!request.getCheckIn().isAfter(LocalDate.now())) {
        throw new IllegalArgumentException(
                "Solo se puede cancelar antes del día de entrada.");
    }

    Payment refundedPayment = null;
    if (requestStatus == Status.CONFIRMADA) {
        refundedPayment = paymentRepository.findByRentalRequestId(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el pago de esta reserva."));
        if (refundedPayment.getStatus() != Payment.Status.COMPLETADO) {
            throw new IllegalArgumentException(
                    "Solo se puede reembolsar un pago completado.");
        }
        refundedPayment.refund();
        paymentRepository.save(refundedPayment);
        request.cancelAfterPayment();
    } else {
        request.cancelBeforePayment();
    }

    RentalRequest savedRequest = rentalRequestRepository.save(request);
    userNotificationService.notifyOwnerOfCancellation(savedRequest);
    if (refundedPayment != null) {
        userNotificationService.notifyTenantOfRefund(
                savedRequest,
                refundedPayment.getAmount());
    }

    return savedRequest;

}

@Transactional
public boolean cancelExpiredPayment(Long requestId) {
    RentalRequest request = rentalRequestRepository
            .findByIdForUpdate(requestId)
            .orElse(null);

    if (request == null
            || request.getStatus() != Status.PENDIENTE_PAGO
            || request.getPaymentDeadline() == null
            || request.getPaymentDeadline().isAfter(LocalDateTime.now())) {
        return false;
    }

    request.expirePaymentDeadline(LocalDateTime.now());
    RentalRequest savedRequest = rentalRequestRepository.save(request);
    userNotificationService.notifyTenantOfPaymentExpiration(savedRequest);
    return true;
}
}
