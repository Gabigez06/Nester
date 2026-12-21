package es.uclm.Nester.service;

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

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.UserNotification;
import es.uclm.Nester.repository.UserNotificationRepository;

class UserNotificationServiceTest {

    @Test
    void confirmationCreatesOneNotificationForOwnerAndOneForTenant() {
        User tenant = user(
                "Inquilina", "tenant@example.test", User.UserRole.INQUILINO);
        User owner = user(
                "Propietario", "owner@example.test", User.UserRole.PROPIETARIO);

        Property property = new Property(
                "Piso de prueba",
                "España",
                "Madrid",
                "28001",
                "Calle de prueba 1",
                Property.PropertyType.PISO,
                2,
                2,
                1,
                2,
                Set.of(),
                "Descripción de prueba",
                new BigDecimal("50.00"),
                owner,
                Property.BookingMode.REQUEST);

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
