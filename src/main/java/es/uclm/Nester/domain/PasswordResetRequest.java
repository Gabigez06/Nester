package es.uclm.Nester.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "password_reset_requests")
public class PasswordResetRequest {

    @Id
    private Long userId;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant requestedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    protected PasswordResetRequest() {
    }

    public PasswordResetRequest(Long userId, String tokenHash, Instant requestedAt, Instant expiresAt) {
        this.userId = userId;
        replaceToken(tokenHash, requestedAt, expiresAt);
    }

    public Long getUserId() {
        return userId;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public void replaceToken(String tokenHash, Instant requestedAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.requestedAt = requestedAt;
        this.expiresAt = expiresAt;
    }
}
