package es.uclm.nester.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.uclm.nester.domain.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByRentalRequestId(Long rentalRequestId);
}
