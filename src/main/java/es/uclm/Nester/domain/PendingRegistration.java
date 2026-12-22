package es.uclm.nester.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "pending_registrations")
public class PendingRegistration {

    @Id
    @Column(length = 255)
    private String email;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant requestedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Version
    private Long version;

    protected PendingRegistration() {
    }

    public PendingRegistration(String email, String tokenHash, Instant requestedAt, Instant expiresAt) {
        this.email = email;
        replaceToken(tokenHash, requestedAt, expiresAt);
    }

    public void replaceToken(String tokenHash, Instant requestedAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.requestedAt = requestedAt;
        this.expiresAt = expiresAt;
    }

    public String getEmail() {
        return email;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }
}
