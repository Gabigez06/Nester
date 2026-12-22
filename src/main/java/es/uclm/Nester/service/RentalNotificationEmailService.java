package es.uclm.nester.service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import es.uclm.nester.domain.RentalRequest.Status;

@Service
public class RentalNotificationEmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RentalNotificationEmailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private final JavaMailSender mailSender;
    private final String sender;
    private final String baseUrl;

    public RentalNotificationEmailService(
            JavaMailSender mailSender,
            @Value("${nester.registration.from}") String sender,
            @Value("${nester.registration.base-url}") String baseUrl) {
        this.mailSender = mailSender;
        this.sender = sender;
        this.baseUrl = trimTrailingSlashes(baseUrl);
    }

    private static String trimTrailingSlashes(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return end == value.length() ? value : value.substring(0, end);
    }

    @TransactionalEventListener
    public void send(Notice notice) {
        String url = baseUrl + "/notificaciones/" + notice.notificationId();
        String summary = """
                %s

                Estado de la solicitud: %s
                Entrada: %s
                Salida: %s
                Fecha del aviso: %s
                """.formatted(
                        notice.message(), notice.status().getLabel(),
                        notice.checkIn().format(DATE), notice.checkOut().format(DATE),
                        notice.createdAt().format(DATE_TIME));
        if (notice.status() == Status.PENDIENTE_PAGO && notice.paymentDeadline() != null) {
            summary += "Fecha límite de pago: " + notice.paymentDeadline().format(DATE_TIME) + "\n";
        }

        String linkLabel = "Ver notificación en Nester";
        String plainText = summary + "\n" + linkLabel + ": " + url;
        String html = "<p>" + HtmlUtils.htmlEscape(summary.stripTrailing()).replace("\n", "<br>\n")
                + "</p><p><a href=\"" + HtmlUtils.htmlEscape(url) + "\">" + linkLabel + "</a></p>";

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(sender, "Nester Reservas");
            helper.setTo(notice.email());
            helper.setSubject(notice.subject());
            helper.setText(plainText, html);
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException exception) {
            LOGGER.warn("No se pudo enviar el correo de la notificación {} ({})",
                    notice.notificationId(), exception.getClass().getSimpleName());
        }
    }

    record Notice(
            Long notificationId,
            String email,
            String subject,
            String message,
            LocalDateTime createdAt,
            Status status,
            LocalDate checkIn,
            LocalDate checkOut,
            LocalDateTime paymentDeadline) {
    }
}
