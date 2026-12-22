package es.uclm.nester.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.PropertyRoom;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.RentalRequest.Status;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.PropertyRoomRepository;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.web.dto.OccupiedPeriodResponse;

@Service
public class RentalRequestService {

    private static final String PROPERTY_NOT_FOUND = "No se ha encontrado el inmueble.";
    private static final int MINIMUM_CHECK_IN_LEAD_DAYS = 2;
    private static final int PERCENTAGE_SCALE = 2;
    private static final List<Status> STATUSES_BLOCKING_DATES = List.of(
            Status.PENDIENTE_PAGO,
            Status.SOLICITADA,
            Status.CONFIRMADA);

    private static final List<Status> STATUSES_BLOCKING_APPROVAL = List.of(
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

        return createRentalRequest(
                propertyId,
                roomId,
                tenant,
                checkIn,
                checkOut,
                guests,
                false);
    }

    @Transactional
    public RentalRequest reserveImmediately(
            Long propertyId,
            Long roomId,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests) {

        return createRentalRequest(
                propertyId,
                roomId,
                tenant,
                checkIn,
                checkOut,
                guests,
                true);
    }

    private RentalRequest createRentalRequest(
            Long propertyId,
            Long roomId,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            boolean immediateReservation) {

        validateTenant(tenant, immediateReservation);
        Property property = findProperty(propertyId);
        if (property.isRoomOnly() && roomId == null) {
            throw new IllegalArgumentException("Selecciona una habitación para continuar.");
        }
        PropertyRoom room = findRoom(roomId, propertyId);
        validateReservationMode(property, immediateReservation);
        validateNotOwner(property, tenant, immediateReservation);
        validateDates(checkIn, checkOut);
        validateNoDuplicateRequest(propertyId, roomId, tenant, checkIn, checkOut, immediateReservation);
        validateGuestCapacity(property, room, guests);
        validateNoConflictingRequest(propertyId, roomId, checkIn, checkOut, room);

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal nightlyPrice = room == null
                ? property.getPricePerNight()
                : room.getPricePerNight();
        BigDecimal totalPrice = nightlyPrice.multiply(BigDecimal.valueOf(nights));

        boolean requiresApproval = !immediateReservation
                && property.getBookingMode() != Property.BookingMode.DIRECT;

        RentalRequest rentalRequest = new RentalRequest(
                property,
                room,
                tenant,
                new RentalRequest.Stay(checkIn, checkOut, guests),
                totalPrice,
                requiresApproval);
        rentalRequest.startPaymentPeriod();

        RentalRequest savedRequest = rentalRequestRepository.save(rentalRequest);
        if (requiresApproval) {
            userNotificationService.notifyOwnerOfRequest(savedRequest);
        }
        return savedRequest;
    }

    private static void validateTenant(User tenant, boolean immediateReservation) {
        if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
            String action = immediateReservation ? "reservar" : "solicitar un alquiler";
            throw new IllegalArgumentException("Solo un inquilino puede " + action + ".");
        }
    }

    private Property findProperty(Long propertyId) {
        return propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException(PROPERTY_NOT_FOUND));
    }

    private PropertyRoom findRoom(Long roomId, Long propertyId) {
        if (roomId == null) {
            return null;
        }
        return propertyRoomRepository.findByIdAndPropertyId(roomId, propertyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La habitación no pertenece a este inmueble."));
    }

    private static void validateReservationMode(Property property, boolean immediateReservation) {
        if (immediateReservation && !property.isImmediateReservationAllowed()) {
            throw new IllegalArgumentException("Este inmueble no permite reserva inmediata.");
        }
    }

    private static void validateNotOwner(Property property, User tenant, boolean immediateReservation) {
        if (Objects.equals(property.getOwner().getId(), tenant.getId())) {
            String action = immediateReservation ? "reservar" : "solicitar";
            throw new IllegalArgumentException("No puedes " + action + " tu propio inmueble.");
        }
    }

    private static void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null
                || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException(
                    "Selecciona fechas válidas de entrada y salida.");
        }
        if (checkIn.isBefore(LocalDate.now().plusDays(MINIMUM_CHECK_IN_LEAD_DAYS))) {
            throw new IllegalArgumentException(
                    "La fecha de entrada debe ser, como mínimo, pasado mañana.");
        }
    }

    private void validateNoDuplicateRequest(
            Long propertyId,
            Long roomId,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            boolean immediateReservation) {
        if (!immediateReservation
                && rentalRequestRepository.countActiveRequests(
                        propertyId,
                        tenant.getId(),
                        roomId,
                        List.of(Status.PENDIENTE_PAGO, Status.SOLICITADA),
                        checkOut,
                        checkIn) > 0) {
            throw new IllegalArgumentException(
                    "Ya tienes una solicitud pendiente para este inmueble en esas fechas.");
        }
    }

    private static void validateGuestCapacity(Property property, PropertyRoom room, int guests) {
        int guestCapacity = room == null ? property.getGuestCapacity() : room.getGuestCapacity();
        if (guests < 1 || guests > guestCapacity) {
            throw new IllegalArgumentException(
                    "El número de huéspedes supera la capacidad del inmueble.");
        }
    }

    private void validateNoConflictingRequest(
            Long propertyId,
            Long roomId,
            LocalDate checkIn,
            LocalDate checkOut,
            PropertyRoom room) {
        if (hasConflictingRequest(propertyId, roomId, checkIn, checkOut, null)) {
            String message = room == null
                    ? "El inmueble o alguna de sus habitaciones ya está ocupado en esas fechas."
                    : "La habitación ya está ocupada en esas fechas.";
            throw new IllegalArgumentException(message);
        }
    }

    @Transactional(readOnly = true)
    public List<OccupiedPeriodResponse> getOccupiedPeriods(
            Long propertyId,
            Long roomId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new IllegalArgumentException(PROPERTY_NOT_FOUND);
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

    @Transactional(readOnly = true)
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
        Long propertyId = propertyRepository.findByIdForUpdate(request.getProperty().getId())
                .orElseThrow(() -> new IllegalArgumentException(PROPERTY_NOT_FOUND))
                .getId();

        LocalDateTime paymentCutoff = request.getPaymentCutoff();
        if (!paymentCutoff.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Ya no queda tiempo para pagar antes de la entrada; no se puede aprobar la solicitud.");
        }

        if (hasConflictingRequest(
                STATUSES_BLOCKING_APPROVAL,
                propertyId,
                request.getRoom() == null ? null : request.getRoom().getId(),
                request.getCheckIn(),
                request.getCheckOut(),
                requestId)) {
            throw new IllegalArgumentException(
                    request.getRoom() == null
                            ? "El inmueble o alguna de sus habitaciones ya está reservado en esas fechas."
                            : "La habitación ya está reservada en esas fechas.");
        }

        request.confirmAfterApproval();
        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyTenantOfDecision(savedRequest);

        return savedRequest;
    }

    private boolean hasConflictingRequest(
            Long propertyId,
            Long roomId,
            LocalDate checkIn,
            LocalDate checkOut,
            Long excludeRequestId) {
        return hasConflictingRequest(
                STATUSES_BLOCKING_DATES,
                propertyId,
                roomId,
                checkIn,
                checkOut,
                excludeRequestId);
    }

    private boolean hasConflictingRequest(
            List<Status> statuses,
            Long propertyId,
            Long roomId,
            LocalDate checkIn,
            LocalDate checkOut,
            Long excludeRequestId) {
        return statuses.stream().anyMatch(status ->
                !rentalRequestRepository.findConflictingRequests(
                        propertyId,
                        status,
                        checkOut,
                        checkIn,
                        roomId,
                        excludeRequestId).isEmpty());
    }

    @Transactional
    public RentalRequest rejectRental(Long requestId, User owner) {
        RentalRequest request = getPendingRequestForOwner(requestId, owner);
        BigDecimal refundAmount = refundRejectedRequest(request, requestId);

        request.reject();

        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyTenantOfDecision(savedRequest);
        if (refundAmount.signum() > 0) {
            userNotificationService.notifyTenantOfRefund(savedRequest, refundAmount);
        }

        return savedRequest;
    }

    private BigDecimal refundRejectedRequest(RentalRequest request, Long requestId) {
        Payment payment = paymentRepository.findByRentalRequestId(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el pago de esta reserva."));
        if (payment.getStatus() != Payment.Status.COMPLETADO) {
            throw new IllegalArgumentException(
                    "Solo se puede reembolsar un pago completado.");
        }

        int refundPercentage = request.getProperty().getPoliticaCancelacion()
                .getRefundPercentage();
        BigDecimal refundAmount = payment.getAmount()
                .multiply(BigDecimal.valueOf(refundPercentage, PERCENTAGE_SCALE))
                .setScale(Payment.CURRENCY_SCALE, RoundingMode.HALF_UP);
        if (refundAmount.signum() > 0) {
            payment.refund(refundAmount);
            paymentRepository.save(payment);
        }
        return refundAmount;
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

    @Transactional(readOnly = true)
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
        validateCancellationTenant(tenant);
        RentalRequest request = findRequestForCancellation(requestId);
        validateCancellationOwnership(request, tenant);
        validateCancellationEligibility(request);

        BigDecimal refundAmount = cancelRequestAndRefundIfNeeded(request, requestId);

        RentalRequest savedRequest = rentalRequestRepository.save(request);
        userNotificationService.notifyOwnerOfCancellation(savedRequest);
        if (refundAmount.signum() > 0) {
            userNotificationService.notifyTenantOfRefund(savedRequest, refundAmount);
        }

        return savedRequest;
    }

    private static void validateCancellationTenant(User tenant) {
        if (tenant == null || tenant.getRole() != UserRole.INQUILINO) {
            throw new IllegalArgumentException(
                    "Solo un inquilino puede cancelar una reserva.");
        }
    }

    private RentalRequest findRequestForCancellation(Long requestId) {
        return rentalRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado la reserva."));
    }

    private static void validateCancellationOwnership(RentalRequest request, User tenant) {
        if (!Objects.equals(request.getTenant().getId(), tenant.getId())) {
            throw new IllegalArgumentException(
                    "Esta reserva no pertenece a tu cuenta.");
        }
    }

    private static void validateCancellationEligibility(RentalRequest request) {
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
    }

    private BigDecimal cancelRequestAndRefundIfNeeded(RentalRequest request, Long requestId) {
        Status requestStatus = request.getStatus();
        if (requestStatus == Status.SOLICITADA
                || requestStatus == Status.CONFIRMADA) {
            return refundPaidRequestAndCancel(request, requestId, requestStatus);
        }

        request.cancelBeforePayment();
        return BigDecimal.ZERO;
    }

    private BigDecimal refundPaidRequestAndCancel(
            RentalRequest request,
            Long requestId,
            Status requestStatus) {
        Payment payment = paymentRepository.findByRentalRequestId(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el pago de esta reserva."));
        if (payment.getStatus() != Payment.Status.COMPLETADO) {
            throw new IllegalArgumentException(
                    "Solo se puede reembolsar un pago completado.");
        }

        int refundPercentage = request.getProperty().getPoliticaCancelacion()
                .getRefundPercentage();
        BigDecimal refundAmount = payment.getAmount()
                .multiply(BigDecimal.valueOf(refundPercentage, PERCENTAGE_SCALE))
                .setScale(Payment.CURRENCY_SCALE, RoundingMode.HALF_UP);
        if (refundAmount.signum() > 0) {
            payment.refund(refundAmount);
            paymentRepository.save(payment);
        }

        if (requestStatus == Status.CONFIRMADA) {
            request.cancelAfterPayment();
        } else {
            request.cancelPaidPendingDecision();
        }
        return refundAmount;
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
