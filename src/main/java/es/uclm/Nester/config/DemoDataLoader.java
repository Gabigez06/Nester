package es.uclm.nester.config;

import java.math.BigDecimal;
import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.UserRepository;

@Component
@Profile("dev")
public class DemoDataLoader implements CommandLineRunner {

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataLoader(
            PropertyRepository propertyRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        User owner = userRepository.findByEmail("propietario@gmail.com")
                .orElseGet(() -> userRepository.save(new User(
                        "Propietario",
                        "Demo",
                        "propietario@gmail.com",
                        "600123456",
                        passwordEncoder.encode("propietario"),
                        UserRole.PROPIETARIO)));

        if (userRepository.findByEmail("usuario@gmail.com").isEmpty()) {
            userRepository.save(new User(
                        "Usuario",
                        "Demo",
                        "usuario@gmail.com",
                        "600654321",
                        passwordEncoder.encode("usuario"),
                        UserRole.INQUILINO));
        }

        if (propertyRepository.count() > 0) {
            return;
        }

        Property property = new Property(
                new Property.Identity(
                        "Apartamento luminoso en el centro", "Espa\u00f1a", "Toledo",
                        "45001", "Calle Mayor, 10", Property.PropertyType.PISO),
                new Property.Capacity(
                        2, 3, 1, 4,
                        Set.of(Property.Complement.WIFI, Property.Complement.LAVADORA)),
                new Property.Offer(
                        "Apartamento de demostraci\u00f3n, c\u00f3modo y bien situado.",
                        new BigDecimal("85.00")),
                owner,
                Property.BookingMode.BOTH,
                Property.PoliticaCancelacion.REEMBOLSABLE);

        propertyRepository.save(property);
    }
}
