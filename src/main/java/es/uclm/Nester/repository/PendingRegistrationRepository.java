package es.uclm.Nester.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.Nester.domain.PendingRegistration;
import jakarta.persistence.LockModeType;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PendingRegistration p where p.email = :email")
    Optional<PendingRegistration> findForUpdate(@Param("email") String email);

    Optional<PendingRegistration> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    @Modifying
    @Query("""
            delete from PendingRegistration p
            where p.email = :email and p.tokenHash = :tokenHash and p.expiresAt > :now
            """)
    int consume(@Param("email") String email, @Param("tokenHash") String tokenHash, @Param("now") Instant now);
}
