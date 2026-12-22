package es.uclm.nester.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.UserNotification;
import es.uclm.nester.repository.UserNotificationRepository;

class UserNotificationServiceTest {

    @Test
    void confirmationCreatesOneNotificationForOwnerAndOneForTenant() {
        User tenant = user(
                "Inquilina", "tenant@example.test", User.UserRole.INQUILINO);
        User owner = user(
                "Propietario", "owner@example.test", User.UserRole.PROPIETARIO);

        Property property = new Property(
                new Property.Details("Piso de prueba",
                        new Property.Location("España", "Madrid", "28001", "Calle de prueba 1"),
                        Property.PropertyType.PISO, new Property.Layout(2, 2, 1, 2),
                        Set.of(), "Descripción de prueba"),
                new Property.Offer(new BigDecimal("50.00"), Property.BookingMode.REQUEST),
                owner);

        RentalRequest request = new RentalRequest(
                property,
                tenant,
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(12),
                1,
                new BigDecimal("100.00"));
        request.startPaymentPeriod();
        request.confirm();

        UserNotificationRepository repository =
                mock(UserNotificationRepository.class);
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        List<UserNotification> saved = new ArrayList<>();

        when(repository.save(any(UserNotification.class))).thenAnswer(invocation -> {
            UserNotification notification = invocation.getArgument(0);
            saved.add(notification);
            return notification;
        });

        UserNotificationService service =
                new UserNotificationService(repository, events);

        service.notifyOfConfirmation(request);

        assertEquals(2, saved.size());
        assertEquals(1L, saved.stream()
                .filter(n -> n.getType() == UserNotification.Type.RESERVA_CONFIRMADA)
                .filter(n -> n.getRecipient() == owner)
                .count());
        assertEquals(1L, saved.stream()
                .filter(n -> n.getType() == UserNotification.Type.RESERVA_CONFIRMADA)
                .filter(n -> n.getRecipient() == tenant)
                .count());
    }

    private static User user(
            String name,
            String email,
            User.UserRole role) {
        return new User(name, "Prueba", email, "600000001", "hash", role);
    }
}
