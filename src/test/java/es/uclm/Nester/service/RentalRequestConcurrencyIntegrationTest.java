package es.uclm.nester.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import es.uclm.nester.domain.Payment;
import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.repository.UserRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rental-request-concurrency;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.show-sql=false"
})
class RentalRequestConcurrencyIntegrationTest {

    @Autowired
    private RentalRequestService rentalRequestService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private RentalRequestRepository rentalRequestRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private UserNotificationService userNotificationService;

    @Test
    void tenantCanRequestDifferentRoomsForTheSameDates() {
        Fixture fixture = createFixture(true);
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(3);

        RentalRequest first = rentalRequestService.requestRental(
                fixture.propertyId(), fixture.firstRoomId(), fixture.tenant(), checkIn, checkOut, 1);
        RentalRequest second = rentalRequestService.requestRental(
                fixture.propertyId(), fixture.secondRoomId(), fixture.tenant(), checkIn, checkOut, 1);

        assertThat(first.getId()).isNotEqualTo(second.getId());
        assertThat(first.getRoom().getId()).isNotEqualTo(second.getRoom().getId());
        assertThat(rentalRequestRepository.findById(first.getId()))
                .get().extracting(RentalRequest::getStatus)
                .isEqualTo(RentalRequest.Status.PENDIENTE_PAGO);
        assertThat(rentalRequestRepository.findById(second.getId()))
                .get().extracting(RentalRequest::getStatus)
                .isEqualTo(RentalRequest.Status.PENDIENTE_PAGO);
    }

    @Test
    void concurrentApprovalsCannotBothApproveOverlappingRequests() throws Exception {
        Fixture fixture = createFixture(false);
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(3);
        Long firstRequestId = createPaidRequest(fixture, fixture.tenant(), checkIn, checkOut);
        User secondTenant = createTenant();
        Long secondRequestId = createPaidRequest(fixture, secondTenant, checkIn.plusDays(1), checkOut.plusDays(1));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> firstApproval = executor.submit(() -> approveAfterGate(
                    firstRequestId, fixture.owner(), ready, start));
            Future<Boolean> secondApproval = executor.submit(() -> approveAfterGate(
                    secondRequestId, fixture.owner(), ready, start));

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(firstApproval.get(10, TimeUnit.SECONDS)
                    ^ secondApproval.get(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }

        assertThat(java.util.stream.Stream.of(firstRequestId, secondRequestId)
                .map(id -> rentalRequestRepository.findById(id).orElseThrow().getStatus()))
                .containsExactlyInAnyOrder(
                        RentalRequest.Status.CONFIRMADA,
                        RentalRequest.Status.SOLICITADA);
    }

    private boolean approveAfterGate(
            Long requestId,
            User owner,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("No se inició la aprobación concurrente.");
        }
        try {
            rentalRequestService.approveRental(requestId, owner);
            return true;
        } catch (IllegalArgumentException conflict) {
            return false;
        }
    }

    private Fixture createFixture(boolean withRooms) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            String suffix = UUID.randomUUID().toString();
            User owner = userRepository.save(new User(
                    "Propietario", "Prueba", "owner-" + suffix + "@nester.test",
                    "600000001", "hash", User.UserRole.PROPIETARIO));
            User tenant = userRepository.save(new User(
                    "Inquilino", "Prueba", "tenant-" + suffix + "@nester.test",
                    "600000002", "hash", User.UserRole.INQUILINO));
            Property property = new Property(
                    new Property.Details("Piso de prueba",
                            new Property.Location("España", "Madrid", "28001", "Calle de prueba 1"),
                            Property.PropertyType.PISO, new Property.Layout(2, 2, 1, 4),
                            Set.of(), "Descripción de prueba"),
                    new Property.Offer(new BigDecimal("50.00"), Property.BookingMode.REQUEST),
                    owner);
            if (withRooms) {
                property.addRoom("Habitación A", 2, new BigDecimal("30.00"));
                property.addRoom("Habitación B", 2, new BigDecimal("35.00"));
            }
            propertyRepository.save(property);
            Long firstRoomId = withRooms ? property.getRooms().get(0).getId() : null;
            Long secondRoomId = withRooms ? property.getRooms().get(1).getId() : null;
            return new Fixture(owner, tenant, property.getId(), firstRoomId, secondRoomId);
        });
    }

    private User createTenant() {
        return new TransactionTemplate(transactionManager).execute(status -> {
            String suffix = UUID.randomUUID().toString();
            return userRepository.save(new User(
                    "Inquilino", "Segundo", "tenant-" + suffix + "@nester.test",
                    "600000003", "hash", User.UserRole.INQUILINO));
        });
    }

    private Long createPaidRequest(
            Fixture fixture,
            User tenant,
            LocalDate checkIn,
            LocalDate checkOut) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Property property = propertyRepository.findById(fixture.propertyId()).orElseThrow();
            RentalRequest request = new RentalRequest(
                    property, tenant, checkIn, checkOut, 1, new BigDecimal("100.00"), true);
            request.startPaymentPeriod();
            RentalRequest saved = rentalRequestRepository.save(request);
            Payment payment = new Payment(saved, Payment.Method.PAYPAL);
            payment.complete();
            paymentRepository.save(payment);
            saved.markPaidPendingDecision();
            return rentalRequestRepository.save(saved).getId();
        });
    }

    private record Fixture(
            User owner,
            User tenant,
            Long propertyId,
            Long firstRoomId,
            Long secondRoomId) {
    }
}
