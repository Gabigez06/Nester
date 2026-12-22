package es.uclm.nester.domain;

import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "email_login_challenges")
public class EmailLoginChallenge {

    @Id
    private Long userId;

    @Column(nullable = false)
    private UUID flowId;

    @Column(length = 32)
    private byte[] codeDigest;

    @Column(nullable = false)
    private Instant sentAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int remainingAttempts;

    protected EmailLoginChallenge() {
    }

    public EmailLoginChallenge(Long userId) {
        this.userId = userId;
    }

    public void start(UUID newFlowId, byte[] digest, Instant now, Duration lifetime, int maxAttempts) {
        flowId = newFlowId;
        remainingAttempts = maxAttempts;
        replaceCode(digest, now, lifetime);
    }

    public void replaceCode(byte[] digest, Instant now, Duration lifetime) {
        codeDigest = digest;
        sentAt = now;
        expiresAt = now.plus(lifetime);
    }

    public UUID getFlowId() {
        return flowId;
    }

    public boolean isPending(UUID expectedFlowId, Instant now) {
        return expectedFlowId.equals(flowId) && codeDigest != null && remainingAttempts > 0
                && expiresAt.isAfter(now);
    }

    public boolean isCoolingDown(Instant now, Duration sendInterval) {
        return codeDigest != null && sentAt.plus(sendInterval).isAfter(now);
    }

    public boolean matchesCode(byte[] candidateDigest) {
        return codeDigest != null && MessageDigest.isEqual(codeDigest, candidateDigest);
    }

    public void recordFailedAttempt() {
        remainingAttempts--;
    }

    public void consume() {
        codeDigest = null;
        remainingAttempts = 0;
    }
}
