package edu.psut.se.gp11.library.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Login and page access (FR-09, NFR-01). Spring Security applies these rules to every request before a
 * controller runs, see uml/activity-login.puml and the access table in docs/architecture.md.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessionRegistry) throws Exception {
        http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/", "/catalog/**", "/login", "/css/**", "/api/health", "/error").permitAll()
                        .requestMatchers("/account/**").authenticated()
                        .requestMatchers("/member/**").hasRole(Role.MEMBER.name())
                        .requestMatchers("/librarian/**").hasRole(Role.LIBRARIAN.name())
                        .requestMatchers("/admin/**").hasRole(Role.ADMIN.name())
                        // An address that nobody listed above is refused, so a new page is never open by accident
                        .anyRequest().denyAll())
                .formLogin(login -> login
                        .loginPage("/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/catalog/search"))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                // -1: any number of sessions per user. The registry lets us end them when an account is disabled.
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl("/login?ended"));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the session registry when a session ends, for example by logging out. */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /** PostgreSQL cannot store the zero character (%00), so a request that contains it gets error 400. */
    @Bean
    StrictHttpFirewall httpFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowedParameterValues(value -> value == null || value.indexOf('\0') < 0);
        return firewall;
    }
}
