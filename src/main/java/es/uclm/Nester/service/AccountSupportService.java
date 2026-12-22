package es.uclm.nester.service;

import java.util.Optional;
import java.util.UUID;

import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import es.uclm.nester.domain.User;
import es.uclm.nester.repository.UserRepository;
import es.uclm.nester.service.EmailLoginService.PendingLogin;

@Service
public class AccountSupportService {

    private static final int MAX_CONTACT_EMAIL_LENGTH = 254;
    private static final int MAX_SUBJECT_LENGTH = 120;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;

    private final EmailLoginService emailLoginService;
    private final UserRepository users;
    private final JavaMailSender mailSender;
    private final String sender;
    private final String supportAddress;

    public AccountSupportService(EmailLoginService emailLoginService, UserRepository users,
            JavaMailSender mailSender, @Value("${nester.registration.from}") String sender,
            @Value("${nester.support.to}") String supportAddress) {
        this.emailLoginService = emailLoginService;
        this.users = users;
        this.mailSender = mailSender;
        this.sender = sender;
        this.supportAddress = supportAddress;
    }

    public Optional<String> findPendingEmail(PendingLogin pending) {
        if (pending == null || !emailLoginService.isPending(pending)) {
            return Optional.empty();
        }

        return users.findById(pending.userId()).map(User::getEmail);
    }

    public String sendRequest(String accountEmail, String contactEmail, String description, String subject) {
        if (contactEmail == null || description == null || subject == null) {
            throw new IllegalArgumentException(
                    "Rellena el correo de contacto, el asunto y la descripción.");
        }

        String contact = contactEmail.strip();
        String details = description.strip();
        String topic = subject.strip();

        if (contact.isEmpty() || topic.isEmpty() || details.isEmpty()) {
            throw new IllegalArgumentException("Rellena el correo de contacto, el asunto y la descripción.");
        }

        if (contact.length() > MAX_CONTACT_EMAIL_LENGTH || !EmailValidator.getInstance().isValid(contact)
                || contact.indexOf('\r') >= 0 || contact.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Introduce un correo de contacto válido.");
        }
        if (topic.length() > MAX_SUBJECT_LENGTH || topic.indexOf('\r') >= 0 || topic.indexOf('\n') >= 0) {
            throw new IllegalArgumentException(
                    "Escribe el asunto en una sola línea de hasta " + MAX_SUBJECT_LENGTH + " caracteres.");
        }
        if (details.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Describe qué ha pasado en un máximo de " + MAX_DESCRIPTION_LENGTH + " caracteres.");
        }

        String reference = UUID.randomUUID().toString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(supportAddress);
        message.setReplyTo(contact);
        message.setSubject("Nester | " + topic + " | " + reference);
        String accountDetails = accountEmail == null ? "" : """
                Correo asociado a la cuenta
                %s

                """.formatted(accountEmail);
        message.setText("""
                Solicitud de soporte de Nester

                %sCorreo de contacto
                %s

                Descripción
                %s
                """.formatted(accountDetails, contact, details));
        mailSender.send(message);
        return reference;
    }
}
