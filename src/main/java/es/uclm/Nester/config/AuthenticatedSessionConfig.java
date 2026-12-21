package es.uclm.Nester.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.repository.UserRepository;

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
                if (session != null && session.getAttribute("usuarioLogueado") instanceof User user
                        && users.findPasswordHashById(user.getId()).filter(user.getPassword()::equals).isEmpty()) {
                    session.invalidate();
                }
                return true;
            }
        }).excludePathPatterns("/css/**", "/js/**", "/images/**", "/favicon.ico", "/error");
    }
}
