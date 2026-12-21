package es.uclm.Nester.service;

import java.util.Optional;
import java.util.UUID;

import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.repository.UserRepository;
import es.uclm.Nester.service.EmailLoginService.PendingLogin;

@Service
public class AccountSupportService {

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

    public String sendRequest(String accountEmail, String contactEmail, String description, String reservationReference) {
        String contact = contactEmail.strip();
        String details = description.strip();
        String reservation = reservationReference.strip();

        if (contact.length() > 254 || !EmailValidator.getInstance().isValid(contact)
                || contact.indexOf('\r') >= 0 || contact.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Introduce un correo de contacto válido.");
        }
        if (details.isEmpty() || details.length() > 1000) {
            throw new IllegalArgumentException("Describe qué ha pasado en un máximo de 1000 caracteres.");
        }
        if (reservation.length() > 40) {
            throw new IllegalArgumentException("La referencia de reserva admite hasta 40 caracteres.");
        }

        String reference = UUID.randomUUID().toString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(supportAddress);
        message.setReplyTo(contact);
        message.setSubject("Nester | Ayuda para acceder a la cuenta | " + reference);
        message.setText("""
                Solicitud de ayuda para acceder a la cuenta de Nester

                Correo asociado a la cuenta
                %s

                Correo de contacto
                %s

                Referencia de reserva
                %s

                Motivo de la solicitud
                %s
                """.formatted(accountEmail, contact, reservation.isEmpty() ? "Sin referencia" : reservation, details));
        mailSender.send(message);
        return reference;
    }
}
