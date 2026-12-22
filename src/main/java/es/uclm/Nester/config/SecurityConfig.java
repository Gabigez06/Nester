package es.uclm.Nester.config;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    public SecurityConfig() {
        super();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SessionUserAuthenticationFilter sessionUserAuthenticationFilter) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(PathRequest.toH2Console()).permitAll()
                .requestMatchers(
                        "/", "/lista", "/registro", "/registro/**", "/login", "/login/**",
                        "/recuperar-contrasena", "/restablecer-contrasena",
                        "/api/propiedades/*/fechas-ocupadas",
                        "/css/**", "/js/**", "/images/**", "/uploads/**", "/favicon.ico", "/error")
                .permitAll()
                .requestMatchers(HttpMethod.GET, "/notificaciones/{notificationId}").permitAll()
                .requestMatchers("/propiedades/nueva", "/propietario/**")
                .hasRole("PROPIETARIO")
                .requestMatchers("/alquileres/**", "/inquilino/**", "/lista-deseos/**")
                .hasRole("INQUILINO")
                .requestMatchers("/pagos/**", "/notificaciones/**", "/logout")
                .authenticated()
                .anyRequest().authenticated());

        http.addFilterBefore(sessionUserAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        http.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                new LoginUrlAuthenticationEntryPoint("/login")));

        http.csrf(csrf -> csrf.ignoringRequestMatchers(PathRequest.toH2Console()));

        http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    @Bean
    public SessionUserAuthenticationFilter sessionUserAuthenticationFilter(
            es.uclm.Nester.repository.UserRepository users) {
        return new SessionUserAuthenticationFilter(users);
    }

    @Bean
    public FilterRegistrationBean<SessionUserAuthenticationFilter> sessionUserFilterRegistration(
            SessionUserAuthenticationFilter filter) {
        FilterRegistrationBean<SessionUserAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
