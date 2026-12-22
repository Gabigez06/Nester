package es.uclm.nester.config;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;

/** Minimal session data needed to identify an authenticated account. */
public record AuthenticatedUserSession(
        Long userId,
        UserRole role,
        String credentialFingerprint) implements Serializable {
    public AuthenticatedUserSession {
        if (userId == null || role == null || credentialFingerprint == null) {
            throw new IllegalArgumentException("El usuario autenticado es obligatorio.");
        }
    }

    public static AuthenticatedUserSession from(User user) {
        return new AuthenticatedUserSession(
                user.getId(), user.getRole(), fingerprint(user.getPassword()));
    }

    public boolean matches(User user) {
        return user != null
                && userId.equals(user.getId())
                && role == user.getRole()
                && MessageDigest.isEqual(
                        credentialFingerprint.getBytes(StandardCharsets.US_ASCII),
                        fingerprint(user.getPassword()).getBytes(StandardCharsets.US_ASCII));
    }

    private static String fingerprint(String passwordHash) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(passwordHash.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible.", exception);
        }
    }
}
