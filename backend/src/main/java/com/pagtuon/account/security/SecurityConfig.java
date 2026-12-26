package com.pagtuon.account.security;

import com.pagtuon.account.domain.Role;
import com.pagtuon.common.logging.SecurityEventLogger;
import com.pagtuon.common.web.ApiErrorWriter;
import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/** Who may call what, how sessions and CSRF tokens work, and how passwords are checked. */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    static final String LOGIN = "/api/auth/login";
    static final String REGISTER = "/api/auth/register";

    private static final int BCRYPT_COST = 12;

    /** The rules every request passes through. Anything not listed needs a signed-in user. */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CsrfTokenRepository csrfTokens,
            SecurityContextRepository contextRepository,
            RateLimitProperties limits,
            ApiErrorWriter errors,
            SecurityEventLogger events) {
        return http
                // Access rules, checked from top to bottom. The first match wins.
                .authorizeHttpRequests(requests -> requests
                        // Let error responses through, or a failure would turn into a 401.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Open to everyone: the CSRF token and the health check.
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/actuator/health").permitAll()
                        // Open to everyone: logging in and registering.
                        .requestMatchers(HttpMethod.POST, LOGIN, REGISTER).permitAll()
                        // Reserved for admins.
                        .requestMatchers("/api/admin/**").hasRole(Role.ADMIN.name())
                        // Everything else is denied to visitors.
                        .anyRequest().authenticated())
                // Every state-changing request must carry the token kept in the session.
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokens))
                // Where the signed-in user is kept between requests.
                .securityContext(context -> context.securityContextRepository(contextRepository))
                // Rate limit first, so that requests without a valid token are counted too.
                .addFilterBefore(new RateLimitFilter(limits, errors, events), CsrfFilter.class)
                // Turn off the built-in log in and log out handling; AuthController does it for a JSON API.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                // Security headers on every response.
                .headers(headers -> headers
                        // The API returns only JSON, so a browser should never load anything because of it.
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER))
                        .permissionsPolicyHeader(permissions -> permissions
                                .policy("camera=(), microphone=(), geolocation=()")))
                // Answer with the API's JSON errors instead of redirects and HTML.
                .exceptionHandling(exceptions -> exceptions
                        // Not signed in: 401.
                        .authenticationEntryPoint((request, response, e) -> errors.write(response,
                                HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please log in."))
                        // Signed in or not, but not allowed: 403, with a clearer message for a stale CSRF token.
                        .accessDeniedHandler((request, response, e) -> {
                            events.accessDenied(request);
                            if (e instanceof CsrfException) {
                                errors.write(response, HttpStatus.FORBIDDEN, "CSRF_INVALID",
                                        "Your session has changed. Reload the page and try again.");
                            } else {
                                errors.write(response, HttpStatus.FORBIDDEN, "FORBIDDEN",
                                        "You do not have access to this.");
                            }
                        }))
                .build();
    }

    /** BCrypt, slow on purpose. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_COST);
    }

    /** For an unknown email this still checks a dummy password, so the response time does not reveal it. */
    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder passwords) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }

    /** Keeps the CSRF token in the session. */
    @Bean
    CsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    /** Keeps the signed-in user in the session. */
    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** What happens to the session when someone logs in. */
    @Bean
    SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrfTokens) {
        // A new session id against session fixation, then a new CSRF token.
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrfTokens)));
    }
}
