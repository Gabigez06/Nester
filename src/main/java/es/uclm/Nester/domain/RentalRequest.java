package es.uclm.nester.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(
        name = "rental_requests",
        indexes = @Index(
                name = "idx_rental_request_status_deadline",
                columnList = "status, payment_deadline"))
public class RentalRequest {

    private static final long PAYMENT_DEADLINE_DAYS = 3;
    private static final long PAYMENT_CUTOFF_HOURS_BEFORE_CHECK_IN = 24;

    public enum Status {
        SOLICITADA("Solicitada"),
        PENDIENTE_PAGO("Pendiente de pago"),
        CONFIRMADA("Confirmada"),
        @Deprecated(forRemoval = false)
        APROBADA("Aprobada"),
        RECHAZADA("Rechazada"),
        CANCELADA("Cancelada");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "property_id", nullable = false)
    private Property property;

    @ManyToOne
    @JoinColumn(name = "room_id")
    private PropertyRoom room;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private User tenant;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;

    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;

    @Column(nullable = false)
    private int guests;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "payment_deadline")
    private LocalDateTime paymentDeadline;

    @Column(name = "requires_approval", nullable = false)
    private boolean requiresApproval;

    protected RentalRequest() {
    }

    public RentalRequest(
            Property property,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            BigDecimal totalPrice) {
        this(property, null, tenant, checkIn, checkOut, guests, totalPrice);
    }

    public RentalRequest(
            Property property,
            PropertyRoom room,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            BigDecimal totalPrice) {
        this(
                property,
                room,
                tenant,
                new Stay(checkIn, checkOut, guests),
                totalPrice,
                property == null || property.getBookingMode() != Property.BookingMode.DIRECT);
    }

    public RentalRequest(
            Property property,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            BigDecimal totalPrice,
            boolean requiresApproval) {
        this(property, null, tenant, new Stay(checkIn, checkOut, guests), totalPrice, requiresApproval);
    }

    public record Stay(LocalDate checkIn, LocalDate checkOut, int guests) {
    }

    public RentalRequest(
            Property property,
            PropertyRoom room,
            User tenant,
            Stay stay,
            BigDecimal totalPrice,
            boolean requiresApproval) {
        this.property = property;
        this.room = room;
        this.tenant = tenant;
        this.checkIn = stay.checkIn();
        this.checkOut = stay.checkOut();
        this.guests = stay.guests();
        this.totalPrice = totalPrice;
        this.status = Status.SOLICITADA;
        this.requestedAt = LocalDateTime.now();
        this.requiresApproval = requiresApproval;
    }

    public Long getId() {
        return id;
    }

    public Property getProperty() {
        return property;
    }

    public PropertyRoom getRoom() {
        return room;
    }

    public User getTenant() {
        return tenant;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public int getGuests() {
        return guests;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public LocalDateTime getPaymentDeadline() {
        return paymentDeadline;
    }

    public boolean isRequiresApproval() {
        return requiresApproval;
    }

    @Deprecated(forRemoval = false)
    public void setStatus(Status status) {
        this.status = status;
    }

    public void startPaymentPeriod() {
        requireStatus(Status.SOLICITADA);
        LocalDateTime deadline = LocalDateTime.now().plusDays(PAYMENT_DEADLINE_DAYS);
        LocalDateTime checkInDeadline = getPaymentCutoff();
        this.paymentDeadline = checkInDeadline.isBefore(deadline)
                ? checkInDeadline
                : deadline;
        this.status = Status.PENDIENTE_PAGO;
    }

    public LocalDateTime getPaymentCutoff() {
        return checkIn.atStartOfDay().minusHours(PAYMENT_CUTOFF_HOURS_BEFORE_CHECK_IN);
    }

    public void markPaidPendingDecision() {
        requireStatus(Status.PENDIENTE_PAGO);
        this.paymentDeadline = null;
        this.status = Status.SOLICITADA;
    }

    public void confirm() {
        if (status != Status.PENDIENTE_PAGO) {
            throw new IllegalStateException(
                    "Solo se puede confirmar una solicitud pendiente de pago.");
        }
        this.status = Status.CONFIRMADA;
    }

    public void confirmAfterApproval() {
        requireStatus(Status.SOLICITADA);
        this.status = Status.CONFIRMADA;
    }

    public void reject() {
        requireStatus(Status.SOLICITADA);
        this.status = Status.RECHAZADA;
    }

    public void cancelBeforePayment() {
        requireStatus(Status.PENDIENTE_PAGO);
        this.status = Status.CANCELADA;
    }

    public void cancelPaidPendingDecision() {
        requireStatus(Status.SOLICITADA);
        this.status = Status.CANCELADA;
    }

    public void cancelAfterPayment() {
        requireStatus(Status.CONFIRMADA);
        this.status = Status.CANCELADA;
    }

    public void expirePaymentDeadline(LocalDateTime now) {
        if (status != Status.PENDIENTE_PAGO
                || paymentDeadline == null
                || paymentDeadline.isAfter(now)) {
            throw new IllegalStateException(
                    "La solicitud no tiene un plazo de pago vencido.");
        }
        this.status = Status.CANCELADA;
    }

    private void requireStatus(Status expectedStatus) {
        if (status != expectedStatus) {
            throw new IllegalStateException(
                    "La solicitud no está en el estado requerido: " + expectedStatus + ".");
        }
    }
}
