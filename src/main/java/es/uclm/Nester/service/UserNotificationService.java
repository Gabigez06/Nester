package es.uclm.nester.service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.RentalRequest.Status;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.UserNotification;
import es.uclm.nester.domain.UserNotification.Type;
import es.uclm.nester.repository.UserNotificationRepository;
import es.uclm.nester.service.RentalNotificationEmailService.Notice;

@Service
public class UserNotificationService {

    private static final DateTimeFormatter PAYMENT_DEADLINE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final UserNotificationRepository notificationRepository;
    private final ApplicationEventPublisher events;

    public UserNotificationService(
            UserNotificationRepository notificationRepository,
            ApplicationEventPublisher events) {
        this.notificationRepository = notificationRepository;
        this.events = events;
    }

    public void notifyOwnerOfRequest(RentalRequest request) {
        User owner = request.getProperty().getOwner();

        String message = request.getTenant().getName()
                + " ha solicitado alquilar "
                + getRequestedUnit(request)
                + " de "
                + request.getProperty().getTitle()
                + ".";

        saveAndSend(new UserNotification(owner, request, Type.SOLICITUD_RECIBIDA, message),
                "Nueva solicitud de alquiler en Nester");
    }

    public void notifyTenantOfDecision(RentalRequest request) {
        Type type;
        String message;

        if (request.getStatus() == Status.CONFIRMADA) {
            type = Type.RESERVA_CONFIRMADA;
            message = "El propietario ha aprobado tu solicitud para "
                    + getRequestedUnit(request)
                    + " de "
                    + request.getProperty().getTitle()
                    + ". Tu reserva está confirmada.";
        } else if (request.getStatus() == Status.RECHAZADA) {
            type = Type.SOLICITUD_RECHAZADA;
            message = "El propietario ha rechazado tu solicitud para "
                    + getRequestedUnit(request)
                    + " de "
                    + request.getProperty().getTitle()
                    + ".";
        } else {
            throw new IllegalArgumentException(
                    "La solicitud todavía no tiene una decisión.");
        }

        UserNotification notification = new UserNotification(request.getTenant(), request, type, message);
        if (type == Type.RESERVA_CONFIRMADA) {
            saveAndSend(notification, "Reserva confirmada en Nester");
        } else {
            notificationRepository.save(notification);
        }
    }

    public void notifyTenantOfApproval(RentalRequest request) {
        String deadline = request.getPaymentDeadline().format(PAYMENT_DEADLINE_FORMAT);
        String message = "El propietario ha aprobado tu solicitud para "
                + getRequestedUnit(request)
                + " de "
                + request.getProperty().getTitle()
                + ". Completa el pago antes del "
                + deadline
                + ".";

        saveAndSend(
                new UserNotification(
                        request.getTenant(),
                        request,
                        Type.SOLICITUD_APROBADA,
                        message),
                "Solicitud aprobada: completa el pago");
    }

    public void notifyOfConfirmation(RentalRequest request) {
        String unit = getRequestedUnit(request) + " de " + request.getProperty().getTitle();
        String subject = "Reserva confirmada en Nester";
        saveAndSend(new UserNotification(
                request.getProperty().getOwner(),
                request,
                Type.RESERVA_CONFIRMADA,
                request.getTenant().getName() + " ha confirmado su reserva de " + unit + "."),
                subject);
        saveAndSend(new UserNotification(
                request.getTenant(),
                request,
                Type.RESERVA_CONFIRMADA,
                "Tu reserva de " + unit + " está confirmada."),
                subject);
    }

    private void saveAndSend(UserNotification notification, String subject) {
        UserNotification saved = notificationRepository.save(notification);
        RentalRequest request = saved.getRentalRequest();
        events.publishEvent(new Notice(
                saved.getId(),
                saved.getRecipient().getEmail(),
                subject,
                saved.getMessage(),
                saved.getCreatedAt(),
                request.getStatus(),
                request.getCheckIn(),
                request.getCheckOut(),
                request.getPaymentDeadline()));
    }

    public void notifyOwnerOfCancellation(RentalRequest request) {
        User owner = request.getProperty().getOwner();

        String message = request.getTenant().getName()
                + " ha cancelado la reserva de "
                + getRequestedUnit(request)
                + " de "
                + request.getProperty().getTitle()
                + ".";

        notificationRepository.save(new UserNotification(
                owner,
                request,
                Type.RESERVA_CANCELADA,
                message));
    }

    public void notifyTenantOfRefund(
            RentalRequest request,
            BigDecimal amount) {
        String message = "Se ha cancelado tu reserva de "
                + getRequestedUnit(request)
                + " de "
                + request.getProperty().getTitle()
                + ". Se ha registrado un reembolso simulado de "
                + amount
                + " €.";

        notificationRepository.save(new UserNotification(
                request.getTenant(),
                request,
                Type.REEMBOLSO_REALIZADO,
                message));
    }

    private String getRequestedUnit(RentalRequest request) {
        return request.getRoom() == null
                ? "la vivienda completa"
                : "la habitación " + request.getRoom().getName();
    }

    public void notifyTenantOfPaymentExpiration(RentalRequest request) {
        String message = "La solicitud para "
                + request.getProperty().getTitle()
                + " se ha cancelado automáticamente porque el plazo de tres días para pagar ha vencido.";

        notificationRepository.save(new UserNotification(
                request.getTenant(),
                request,
                Type.PAGO_CADUCADO,
                message));
    }

    public List<UserNotification> getNotificationsFor(User recipient) {
        return notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(recipient.getId());
    }

    @Transactional
    public Optional<UserNotification> openForRecipient(Long notificationId, User recipient) {
        Optional<UserNotification> notification =
                notificationRepository.findByIdAndRecipientId(notificationId, recipient.getId());
        notification.ifPresent(UserNotification::markAsRead);
        return notification;
    }

    public long countUnreadFor(User recipient) {
        return notificationRepository
                .countByRecipientIdAndReadFalse(recipient.getId());
    }

    public void markAsRead(Long notificationId, User recipient) {
        UserNotification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado la notificación."));

        if (!Objects.equals(
                notification.getRecipient().getId(),
                recipient.getId())) {
            throw new IllegalArgumentException(
                    "No puedes modificar la notificación de otro usuario.");
        }

        notification.markAsRead();
        notificationRepository.save(notification);
    }

    @Transactional
    public void deleteForRecipient(Long notificationId, User recipient) {
        UserNotification notification = notificationRepository
                .findByIdAndRecipientId(notificationId, recipient.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado la notificación."));

        notificationRepository.delete(notification);
    }
}
