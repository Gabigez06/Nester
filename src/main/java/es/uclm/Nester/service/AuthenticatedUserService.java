package es.uclm.Nester.service;

import java.util.Optional;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Service;

import es.uclm.Nester.config.AuthenticatedUserSession;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.repository.UserRepository;

@Service
public class AuthenticatedUserService {

    private static final String AUTHENTICATED_USER = "usuarioLogueado";

    private final UserRepository users;

    public AuthenticatedUserService(UserRepository users) {
        this.users = users;
    }

    public Optional<User> findUser(HttpSession session) {
        Object value = session.getAttribute(AUTHENTICATED_USER);
        if (!(value instanceof AuthenticatedUserSession account)) {
            return Optional.empty();
        }
        return users.findById(account.userId())
                .filter(account::matches);
    }

    public boolean isAuthenticated(HttpSession session) {
        Object value = session.getAttribute(AUTHENTICATED_USER);
        return value instanceof AuthenticatedUserSession account
                && users.findById(account.userId())
                        .filter(account::matches)
                        .isPresent();
    }
}
