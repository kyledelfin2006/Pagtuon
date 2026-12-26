package com.pagtuon.account.controller;

import com.pagtuon.account.dto.CsrfView;
import com.pagtuon.account.dto.LoginRequest;
import com.pagtuon.account.dto.RegisterRequest;
import com.pagtuon.account.dto.UserView;
import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.account.security.LoginAttemptLimiter;
import com.pagtuon.account.service.AccountService;
import com.pagtuon.common.exception.ApiException;
import com.pagtuon.common.logging.SecurityEventLogger;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registering, logging in and logging out, using a session cookie. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private static final Duration SESSION_TIMEOUT = Duration.ofHours(2);

    private final AccountService accounts;
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionStrategy;
    private final SecurityContextRepository contextRepository;
    private final LoginAttemptLimiter attempts;
    private final SecurityEventLogger events;

    AuthController(
            AccountService accounts,
            AuthenticationManager authenticationManager,
            SessionAuthenticationStrategy sessionStrategy,
            SecurityContextRepository contextRepository,
            LoginAttemptLimiter attempts,
            SecurityEventLogger events) {
        this.accounts = accounts;
        this.authenticationManager = authenticationManager;
        this.sessionStrategy = sessionStrategy;
        this.contextRepository = contextRepository;
        this.attempts = attempts;
        this.events = events;
    }

    /** Must be fetched again after log in and log out, because both replace the token. */
    @GetMapping("/csrf")
    CsrfView csrf(CsrfToken token) {
        return new CsrfView(token.getHeaderName(), token.getToken());
    }

    /** Creates an account. It does not log the user in; the web app does that next. */
    @PostMapping("/register")
    UserView register(@Valid @RequestBody RegisterRequest request) {
        return accounts.register(request);
    }

    /**
     * Checks the password and starts a session.
     *
     * @return the signed-in user
     * @throws ApiException 401 for a wrong email or password, 429 after too many failures for the account
     */
    @PostMapping("/login")
    UserView login(
            @Valid @RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
        // Refuse a blocked account before the password is even checked.
        attempts.requireAllowed(login.email());
        // Throws for a wrong email or password, and counts the failure.
        Authentication authentication = authenticate(login, request);
        // A successful log in clears the account's failures.
        attempts.reset(login.email());

        // A new session id, so an id planted in the browser before log in is worthless. Also a new CSRF token.
        sessionStrategy.onAuthentication(authentication, request, response);

        // Spring Security only saves the user in the session by itself for its built-in login forms.
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        // Put the user in a fresh security context for this request.
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        // Save it in the session, so later requests are signed in.
        contextRepository.saveContext(context, request, response);
        // Signed-in sessions last longer while idle than anonymous ones.
        request.getSession().setMaxInactiveInterval((int) SESSION_TIMEOUT.toSeconds());

        // Log the event by user id, never by email.
        CurrentUser user = (CurrentUser) authentication.getPrincipal();
        events.loggedIn(user.id(), request);
        return user.toView();
    }

    /** Ends the session and removes its cookie. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        // Invalidates the session and clears the security context.
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        // Tells the browser to drop the session cookie.
        new CookieClearingLogoutHandler("JSESSIONID").logout(request, response, authentication);
    }

    /** Checks the credentials, recording and logging a failure. */
    private Authentication authenticate(LoginRequest login, HttpServletRequest request) {
        try {
            // Loads the user and compares the password with the stored hash.
            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(login.email(), login.password()));
        } catch (AuthenticationException e) {
            // Count it against the account and log it.
            attempts.recordFailure(login.email());
            events.loginFailed(request);
            // The same answer for an unknown email and a wrong password.
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Wrong email or password.");
        }
    }
}
