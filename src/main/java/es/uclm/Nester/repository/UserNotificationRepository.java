package es.uclm.nester.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.nester.domain.UserNotification;

public interface UserNotificationRepository
        extends JpaRepository<UserNotification, Long> {

    List<UserNotification> findByRecipientIdOrderByCreatedAtDesc(
            Long recipientId);

    List<UserNotification> findByRecipientIdAndReadFalseOrderByCreatedAtDesc(
            Long recipientId);

    long countByRecipientIdAndReadFalse(Long recipientId);

    Optional<UserNotification> findByIdAndRecipientId(Long id, Long recipientId);

    @Modifying
    @Query("delete from UserNotification notification where notification.rentalRequest.property.id = :propertyId")
    void deleteByPropertyId(@Param("propertyId") Long propertyId);
}
