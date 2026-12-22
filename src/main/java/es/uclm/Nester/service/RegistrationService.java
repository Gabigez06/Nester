package es.uclm.nester.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import es.uclm.nester.domain.PendingRegistration;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PendingRegistrationRepository;
import es.uclm.nester.repository.UserRepository;

@Service
public class RegistrationService {

    private static final Duration LINK_LIFETIME = Duration.ofMinutes(30);
    private static final Duration RESEND_INTERVAL = Duration.ofMinutes(1);
    private static final int TOKEN_RANDOM_BYTES = 32;
    private static final Pattern TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final PendingRegistrationRepository pendingRegistrations;
    private final UserRepository userRepository;
    private final UserService userService;
    private final JavaMailSender mailSender;
    private final String baseUrl;
    private final String fromAddress;
    private final SecureRandom random = new SecureRandom();

    public RegistrationService(
            PendingRegistrationRepository pendingRegistrations,
            UserRepository userRepository,
            UserService userService,
            JavaMailSender mailSender,
            @Value("${nester.registration.base-url}") String baseUrl,
            @Value("${nester.registration.from}") String fromAddress) {
        this.pendingRegistrations = pendingRegistrations;
        this.userRepository = userRepository;
        this.userService = userService;
        this.mailSender = mailSender;
        this.baseUrl = baseUrl;
        this.fromAddress = fromAddress;
    }

    @Transactional
    public void requestConfirmation(String email) {
        String normalizedEmail = UserService.normalizeRegistrationEmail(email);
        PendingRegistration pending = pendingRegistrations.findForUpdate(normalizedEmail).orElse(null);
        if (userRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        Instant now = Instant.now();
        if (pending != null && pending.getRequestedAt().plus(RESEND_INTERVAL).isAfter(now)) {
            return;
        }

        byte[] tokenBytes = new byte[TOKEN_RANDOM_BYTES];
        random.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String tokenHash = hash(token);
        Instant expiresAt = now.plus(LINK_LIFETIME);
        if (pending == null) {
            pending = new PendingRegistration(normalizedEmail, tokenHash, now, expiresAt);
        } else {
            pending.replaceToken(tokenHash, now, expiresAt);
        }

        pendingRegistrations.saveAndFlush(pending);
        // Un fallo SMTP revierte la solicitud y permite volver a enviarla.
        sendConfirmation(normalizedEmail, token);
    }

    @Transactional(readOnly = true)
    public Optional<String> findPendingEmail(String token) {
        return findPendingEmailInternal(token);
    }

    private Optional<String> findPendingEmailInternal(String token) {
        if (token == null || !TOKEN_FORMAT.matcher(token).matches()) {
            return Optional.empty();
        }

        return pendingRegistrations.findByTokenHashAndExpiresAtAfter(hash(token), Instant.now())
                .map(PendingRegistration::getEmail);
    }

    @Transactional
    public void completeRegistration(String token, String name, String surname, String phone, String password,
            UserRole role) {
        String email = findPendingEmailInternal(token)
                .orElseThrow(InvalidRegistrationLinkException::new);
        if (pendingRegistrations.consume(email, hash(token), Instant.now()) == 0) {
            throw new InvalidRegistrationLinkException();
        }

        // Si el alta falla, la transacción restaura el enlace para corregir el formulario.
        userService.register(name, surname, email, phone, password, role);
    }

    private void sendConfirmation(String email, String token) {
        String link = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("registro", "confirmar")
                .queryParam("token", token)
                .build()
                .toUriString();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject("Confirma tu correo para registrarte en Nester");
        message.setText("""
                Abre este enlace para completar tu registro en Nester:

                %s

                El enlace caduca en %d minutos. Si no solicitaste el registro, puedes ignorar este mensaje.
                """.formatted(link, LINK_LIFETIME.toMinutes()));

        mailSender.send(message);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible.", exception);
        }
    }

    public static class InvalidRegistrationLinkException extends RuntimeException {
    }
}
