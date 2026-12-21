package es.uclm.Nester.config;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.repository.UserRepository;

/** Rebuilds Spring Security authentication from the minimal authenticated session record. */
public class SessionUserAuthenticationFilter extends OncePerRequestFilter {

    private final UserRepository users;

    public SessionUserAuthenticationFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute("usuarioLogueado");

        if (value instanceof AuthenticatedUserSession account) {
            User user = users.findById(account.userId()).orElse(null);
            if (!account.matches(user)) {
                session.removeAttribute("usuarioLogueado");
            } else {
                var authentication = new UsernamePasswordAuthenticationToken(
                        account,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + account.role().name())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }
}
