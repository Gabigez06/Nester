package es.uclm.Nester.web;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import es.uclm.Nester.domain.RentalRequest;
import es.uclm.Nester.domain.RentalRequest.Status;

public final class PaymentDeadlineCountdown {

    private PaymentDeadlineCountdown() {
    }

    public static Map<Long, Long> secondsRemaining(
            Collection<RentalRequest> requests) {
        LocalDateTime now = LocalDateTime.now();
        Map<Long, Long> remainingSeconds = new HashMap<>();

        for (RentalRequest request : requests) {
            if (request.getStatus() != Status.PENDIENTE_PAGO
                    || request.getPaymentDeadline() == null) {
                continue;
            }

            long seconds = Duration.between(now, request.getPaymentDeadline())
                    .getSeconds();
            remainingSeconds.put(request.getId(), Math.max(0, seconds));
        }

        return remainingSeconds;
    }
}
