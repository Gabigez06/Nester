package es.uclm.nester.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import es.uclm.nester.domain.PasswordResetRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.repository.EmailLoginChallengeRepository;
import es.uclm.nester.repository.PasswordResetRequestRepository;
import es.uclm.nester.repository.UserRepository;

@Service
public class PasswordRecoveryService {

    private static final int MAX_EMAIL_LENGTH = 255;
    private static final int TOKEN_RANDOM_BYTES = 32;

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordRecoveryService.class);
    private static final Duration LINK_LIFETIME = Duration.ofMinutes(20);
    private static final Duration SEND_INTERVAL = Duration.ofMinutes(1);
    private static final Pattern TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final PasswordResetRequestRepository resetRequests;
    private final UserRepository users;
    private final EmailLoginChallengeRepository loginChallenges;
    private final UserService userService;
    private final JavaMailSender mailSender;
    private final TransactionTemplate transactions;
    private final String baseUrl;
    private final String sender;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecoveryService(PasswordResetRequestRepository resetRequests, UserRepository users,
            EmailLoginChallengeRepository loginChallenges, UserService userService, JavaMailSender mailSender,
            TransactionTemplate transactions, @Value("${nester.registration.base-url}") String baseUrl,
            @Value("${nester.registration.from}") String sender) {
        this.resetRequests = resetRequests;
        this.users = users;
        this.loginChallenges = loginChallenges;
        this.userService = userService;
        this.mailSender = mailSender;
        this.transactions = transactions;
        this.baseUrl = baseUrl;
        this.sender = sender;
    }

    @Async("passwordRecoveryExecutor")
    public void requestLink(String email) {
        if (email == null) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty() || normalizedEmail.length() > MAX_EMAIL_LENGTH) {
            return;
        }

        try {
            transactions.executeWithoutResult(status ->
                    users.findByEmailForUpdate(normalizedEmail).ifPresent(this::issueLink));
        } catch (MailException exception) {
            // La transacción conserva una solicitud anterior si el envío nuevo falla.
            LOGGER.warn("No se pudo enviar un correo de recuperación de contraseña.");
        }
    }

    @Transactional(readOnly = true)
    public boolean isValidLink(String token) {
        return isTokenWellFormed(token)
                && resetRequests.existsByTokenHashAndExpiresAtAfter(hash(token), Instant.now());
    }

    @Transactional
    public ResetAccount resetPassword(String token, String password, String repeatedPassword) {
        if (!isTokenWellFormed(token)) {
            throw new InvalidResetLinkException();
        }

        String tokenHash = hash(token);
        PasswordResetRequest resetRequest = resetRequests
                .findByTokenHashAndExpiresAtAfter(tokenHash, Instant.now())
                .orElseThrow(InvalidResetLinkException::new);
        User account = users.findByIdForUpdate(resetRequest.getUserId()).orElseThrow(InvalidResetLinkException::new);
        if (resetRequests.consume(account.getId(), tokenHash, Instant.now()) == 0) {
            throw new InvalidResetLinkException();
        }

        if (!Objects.equals(password, repeatedPassword)) {
            throw new IllegalArgumentException("Las contraseñas no coinciden.");
        }
        userService.changePassword(account, password);
        loginChallenges.deleteById(account.getId());
        return new ResetAccount(account.getId(), account.getEmail());
    }

    @Async("passwordRecoveryExecutor")
    public void sendPasswordChangedNotice(String email) {
        try {
            sendEmail(email, "Has cambiado tu contraseña en Nester", """
                    La contraseña de tu cuenta de Nester se ha restablecido.
                    Si no lo has hecho tú, contacta con el equipo de Nester.
                    """);
        } catch (MailException exception) {
            LOGGER.warn("No se pudo enviar el aviso de cambio de contraseña.");
        }
    }

    private void issueLink(User account) {
        Instant now = Instant.now();
        PasswordResetRequest previousRequest = resetRequests.findById(account.getId()).orElse(null);
        if (previousRequest != null && previousRequest.getRequestedAt().plus(SEND_INTERVAL).isAfter(now)) {
            return;
        }

        byte[] randomBytes = new byte[TOKEN_RANDOM_BYTES];
        random.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String tokenHash = hash(token);
        Instant expiresAt = now.plus(LINK_LIFETIME);
        if (previousRequest == null) {
            resetRequests.saveAndFlush(new PasswordResetRequest(account.getId(), tokenHash, now, expiresAt));
        } else {
            previousRequest.replaceToken(tokenHash, now, expiresAt);
            resetRequests.flush();
        }

        String link = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("restablecer-contrasena")
                .queryParam("token", token)
                .build()
                .toUriString();
        sendEmail(account.getEmail(), "Restablece tu contraseña de Nester", """
                Abre este enlace para elegir una contraseña nueva:

                %s

                El enlace caduca en %d minutos. Si no solicitaste este cambio, puedes ignorar el mensaje.
                """.formatted(link, LINK_LIFETIME.toMinutes()));
    }

    private void sendEmail(String email, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    private static boolean isTokenWellFormed(String token) {
        return token != null && TOKEN_FORMAT.matcher(token).matches();
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible.", exception);
        }
    }

    public record ResetAccount(Long userId, String email) {
    }

    public static class InvalidResetLinkException extends RuntimeException {
    }
}
