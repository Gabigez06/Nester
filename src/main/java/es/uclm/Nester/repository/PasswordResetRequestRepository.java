package es.uclm.Nester.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.Nester.domain.PasswordResetRequest;

public interface PasswordResetRequestRepository extends JpaRepository<PasswordResetRequest, Long> {

    Optional<PasswordResetRequest> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    boolean existsByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    @Modifying
    @Query("""
            delete from PasswordResetRequest r
            where r.userId = :userId and r.tokenHash = :tokenHash and r.expiresAt > :now
            """)
    int consume(@Param("userId") Long userId, @Param("tokenHash") String tokenHash, @Param("now") Instant now);
}
