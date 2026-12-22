package es.uclm.nester.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import es.uclm.nester.repository.UserRepository;

@Configuration
public class AuthenticatedSessionConfig implements WebMvcConfigurer {

    private final UserRepository users;

    public AuthenticatedSessionConfig(UserRepository users) {
        this.users = users;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                HttpSession session = request.getSession(false);
                if (session != null
                        && session.getAttribute("usuarioLogueado") instanceof AuthenticatedUserSession account
                        && users.findById(account.userId())
                                .filter(account::matches).isEmpty()) {
                    session.removeAttribute("usuarioLogueado");
                }
                return true;
            }
        }).excludePathPatterns("/css/**", "/js/**", "/images/**", "/favicon.ico", "/error");
    }
}
