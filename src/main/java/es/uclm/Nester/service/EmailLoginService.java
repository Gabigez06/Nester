package es.uclm.nester.service;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.domain.EmailLoginChallenge;
import es.uclm.nester.domain.User;
import es.uclm.nester.repository.EmailLoginChallengeRepository;
import es.uclm.nester.repository.UserRepository;

@Service
public class EmailLoginService {

    private static final Duration CODE_LIFETIME = Duration.ofMinutes(5);
    private static final Duration SEND_INTERVAL = Duration.ofMinutes(1);
    private static final int MAX_ATTEMPTS = 5;
    private static final int HMAC_KEY_LENGTH_BYTES = 32;
    private static final Pattern CODE_FORMAT = Pattern.compile("\\d{6}");
    private static final String MAC_ALGORITHM = "HmacSHA256";

    private final EmailLoginChallengeRepository challenges;
    private final UserRepository users;
    private final JavaMailSender mailSender;
    private final String sender;
    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec codeKey;

    public EmailLoginService(EmailLoginChallengeRepository challenges, UserRepository users,
            JavaMailSender mailSender, @Value("${nester.registration.from}") String sender) {
        this.challenges = challenges;
        this.users = users;
        this.mailSender = mailSender;
        this.sender = sender;

        byte[] key = new byte[HMAC_KEY_LENGTH_BYTES];
        random.nextBytes(key);
        codeKey = new SecretKeySpec(key, MAC_ALGORITHM);
    }

    @Transactional
    public PendingLogin start(User authenticatedByPassword) {
        String verifiedPasswordHash = authenticatedByPassword.getPassword();
        User account = lockAccount(authenticatedByPassword.getId());
        if (users.findPasswordHashById(account.getId()).filter(verifiedPasswordHash::equals).isEmpty()) {
            throw new ChallengeUnavailableException("La contraseña ha cambiado. Vuelve a iniciar sesión.");
        }
        EmailLoginChallenge challenge = challenges.findById(account.getId())
                .orElseGet(() -> new EmailLoginChallenge(account.getId()));

        Instant now = Instant.now();
        checkSendInterval(challenge, now);

        UUID flowId = UUID.randomUUID();
        String code = generateCode(challenge);
        challenge.start(flowId, digest(flowId, code), now, CODE_LIFETIME, MAX_ATTEMPTS);
        challenges.saveAndFlush(challenge);
        sendCode(account.getEmail(), code);
        return new PendingLogin(account.getId(), flowId);
    }

    @Transactional(readOnly = true)
    public boolean isPending(PendingLogin pending) {
        Instant now = Instant.now();
        return challenges.findById(pending.userId())
                .filter(challenge -> challenge.isPending(pending.flowId(), now))
                .isPresent();
    }

    @Transactional
    public void resend(PendingLogin pending) {
        User account = lockAccount(pending.userId());
        Instant now = Instant.now();
        EmailLoginChallenge challenge = findPendingChallenge(pending, now)
                .orElseThrow(() -> new ChallengeUnavailableException("Vuelve a iniciar sesión para pedir un código."));
        checkSendInterval(challenge, now);

        String code = generateCode(challenge);
        challenge.replaceCode(digest(pending.flowId(), code), now, CODE_LIFETIME);
        challenges.flush();
        sendCode(account.getEmail(), code);
    }

    @Transactional
    public Optional<User> verify(PendingLogin pending, String code) {
        Optional<User> account = users.findByIdForUpdate(pending.userId());
        if (account.isEmpty()) {
            return Optional.empty();
        }

        Optional<EmailLoginChallenge> pendingChallenge = findPendingChallenge(pending, Instant.now());
        if (pendingChallenge.isEmpty()) {
            return Optional.empty();
        }

        EmailLoginChallenge challenge = pendingChallenge.get();
        if (code == null || !CODE_FORMAT.matcher(code).matches()
                || !challenge.matchesCode(digest(pending.flowId(), code))) {
            challenge.recordFailedAttempt();
            return Optional.empty();
        }

        challenge.consume();
        return account;
    }

    private User lockAccount(Long userId) {
        return users.findByIdForUpdate(userId)
                .orElseThrow(() -> new ChallengeUnavailableException("Vuelve a iniciar sesión para pedir un código."));
    }

    private Optional<EmailLoginChallenge> findPendingChallenge(PendingLogin pending, Instant now) {
        return challenges.findById(pending.userId())
                .filter(challenge -> challenge.isPending(pending.flowId(), now));
    }

    private static void checkSendInterval(EmailLoginChallenge challenge, Instant now) {
        if (challenge.isCoolingDown(now, SEND_INTERVAL)) {
            throw new ChallengeUnavailableException("Espera un minuto entre solicitudes de código.");
        }
    }

    private String generateCode(EmailLoginChallenge challenge) {
        String code;
        do {
            code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        } while (challenge.getFlowId() != null && challenge.matchesCode(digest(challenge.getFlowId(), code)));
        return code;
    }

    private byte[] digest(UUID flowId, String code) {
        try {
            Mac mac = Mac.getInstance(MAC_ALGORITHM);
            mac.init(codeKey);
            return mac.doFinal((flowId + ":" + code).getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudo proteger el código de inicio de sesión.", exception);
        }
    }

    private void sendCode(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject("Tu código de inicio de sesión en Nester");
        message.setText("""
                Tu código de inicio de sesión es: %s

                Introdúcelo en la pantalla de Nester donde solicitaste el acceso.
                El código caduca en %d minutos. Si no solicitaste este acceso, ignora el mensaje.
                """.formatted(code, CODE_LIFETIME.toMinutes()));
        mailSender.send(message);
    }

    public record PendingLogin(Long userId, UUID flowId) implements Serializable {
    }

    public static class ChallengeUnavailableException extends RuntimeException {
        public ChallengeUnavailableException(String message) {
            super(message);
        }
    }
}
