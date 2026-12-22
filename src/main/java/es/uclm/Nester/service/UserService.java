package es.uclm.nester.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.UserRepository;

@Service
public class UserService {

    private static final String EMAIL_REQUIRED = "El email es obligatorio.";
    private static final int MAX_PROFILE_FIELD_LENGTH = 255;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(
            String name,
            String surname,
            String email,
            String phone,
            String password,
            UserRole role) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }

        if (surname == null || surname.isBlank()) {
            throw new IllegalArgumentException("Los apellidos son obligatorios.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(EMAIL_REQUIRED);
        }

        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("El teléfono es obligatorio.");
        }

        validateNewPassword(password);

        if (role == null) {
            throw new IllegalArgumentException("Selecciona un tipo de usuario.");
        }

        String normalizedName = name.trim();
        String normalizedSurname = surname.trim();
        String normalizedEmail = normalizeRegistrationEmail(email);
        String normalizedPhone = phone.trim();

        if (normalizedName.length() > MAX_PROFILE_FIELD_LENGTH
                || normalizedSurname.length() > MAX_PROFILE_FIELD_LENGTH
                || normalizedPhone.length() > MAX_PROFILE_FIELD_LENGTH) {
            throw new IllegalArgumentException(
                    "El nombre, los apellidos y el teléfono admiten hasta " + MAX_PROFILE_FIELD_LENGTH + " caracteres.");
        }

        // Acepta números con +, espacios, guiones o paréntesis.
        String phoneDigits = normalizedPhone.replaceAll("[\\s()-]", "");
        if (!phoneDigits.matches("\\+?\\d{7,15}")) {
            throw new IllegalArgumentException("El formato del teléfono no es válido.");
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Ese email ya está registrado.");
        }

        User user = new User(
                normalizedName,
                normalizedSurname,
                normalizedEmail,
                normalizedPhone,
                passwordEncoder.encode(password),
                role
        );

        return userRepository.save(user);
    }

    void changePassword(User user, String newPassword) {
        validateNewPassword(newPassword);
        user.updatePasswordHash(passwordEncoder.encode(newPassword));
    }

    private static void validateNewPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }
        if (password.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("La contraseña es demasiado larga.");
        }
    }

    static String normalizeRegistrationEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(EMAIL_REQUIRED);
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > MAX_EMAIL_LENGTH || !EmailValidator.getInstance().isValid(normalizedEmail)) {
            throw new IllegalArgumentException("El formato del email no es válido.");
        }
        return normalizedEmail;
    }

    public User login(String email, String password) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(EMAIL_REQUIRED);
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        // Buscamos al usuario por email. Si no existe, lanzamos error genérico por seguridad.
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Email o contraseña incorrectos."));

        // Comprobamos la contraseña usando el PasswordEncoder (BCrypt)
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Email o contraseña incorrectos.");
        }

        return user;
    }
}
