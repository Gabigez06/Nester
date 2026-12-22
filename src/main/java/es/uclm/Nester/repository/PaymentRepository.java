package es.uclm.nester.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.nester.domain.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByRentalRequestId(Long rentalRequestId);

    @Modifying
    @Query("delete from Payment payment where payment.rentalRequest.property.id = :propertyId")
    void deleteByPropertyId(@Param("propertyId") Long propertyId);
}
