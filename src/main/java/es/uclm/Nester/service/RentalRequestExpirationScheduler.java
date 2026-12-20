package es.uclm.Nester.service;

import java.time.LocalDateTime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import es.uclm.Nester.domain.RentalRequest.Status;
import es.uclm.Nester.repository.RentalRequestRepository;

@Component
public class RentalRequestExpirationScheduler {

    private static final long CHECK_INTERVAL_MILLIS = 5 * 60 * 1000;

    private final RentalRequestRepository rentalRequestRepository;
    private final RentalRequestService rentalRequestService;

    public RentalRequestExpirationScheduler(
            RentalRequestRepository rentalRequestRepository,
            RentalRequestService rentalRequestService) {
        this.rentalRequestRepository = rentalRequestRepository;
        this.rentalRequestService = rentalRequestService;
    }

    @Scheduled(fixedDelay = CHECK_INTERVAL_MILLIS)
    public void cancelExpiredPaymentRequests() {
        LocalDateTime now = LocalDateTime.now();
        rentalRequestRepository
                .findByStatusAndPaymentDeadlineLessThanEqual(
                        Status.PENDIENTE_PAGO,
                        now)
                .forEach(request ->
                        rentalRequestService.cancelExpiredPayment(request.getId()));
    }
}
