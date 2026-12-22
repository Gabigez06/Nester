package es.uclm.nester.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class Payment {

    public static final int CURRENCY_SCALE = 2;

    public enum Method {
        TARJETA_CREDITO,
        TARJETA_DEBITO,
        PAYPAL
    }

    public enum Status {
        PENDIENTE,
        COMPLETADO,
        FALLIDO,
        REEMBOLSADO
    }

    public enum SimulatedResult {
        APROBADO,
        FALLIDO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "rental_request_id", nullable = false, unique = true)
    private RentalRequest rentalRequest;

    @Column(nullable = false, precision = 10, scale = CURRENCY_SCALE)
    private BigDecimal amount;

    @Column(precision = 10, scale = CURRENCY_SCALE)
    private BigDecimal refundedAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Method method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Payment() {
    }

    public Payment(RentalRequest rentalRequest, Method method) {
        this.rentalRequest = rentalRequest;
        this.amount = rentalRequest.getTotalPrice();
        this.method = method;
        this.status = Status.PENDIENTE;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void startRetry(Method method) {
        if (status != Status.FALLIDO && status != Status.PENDIENTE) {
            throw new IllegalStateException(
                    "Solo se puede reintentar un pago fallido o pendiente.");
        }

        this.method = method;
        this.status = Status.PENDIENTE;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete() {
        requireStatus(Status.PENDIENTE);
        this.status = Status.COMPLETADO;
        this.updatedAt = LocalDateTime.now();
    }

    public void fail() {
        requireStatus(Status.PENDIENTE);
        this.status = Status.FALLIDO;
        this.updatedAt = LocalDateTime.now();
    }

    public void refund() {
        refund(amount);
    }

    public void refund(BigDecimal refundAmount) {
        requireStatus(Status.COMPLETADO);
        if (refundAmount == null || refundAmount.signum() <= 0
                || refundAmount.compareTo(amount) > 0) {
            throw new IllegalArgumentException(
                    "El reembolso debe ser positivo y no superar el importe pagado.");
        }

        this.refundedAmount = refundAmount.setScale(CURRENCY_SCALE);
        this.status = Status.REEMBOLSADO;
        this.updatedAt = LocalDateTime.now();
    }

    private void requireStatus(Status expectedStatus) {
        if (status != expectedStatus) {
            throw new IllegalStateException(
                    "El pago no está en el estado requerido: " + expectedStatus + ".");
        }
    }

    public Long getId() {
        return id;
    }

    public RentalRequest getRentalRequest() {
        return rentalRequest;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getRefundedAmount() {
        if (status == Status.REEMBOLSADO && refundedAmount == null) {
            // Los reembolsos anteriores al registro del importe siempre eran totales.
            return amount;
        }
        return refundedAmount;
    }

    public Method getMethod() {
        return method;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
