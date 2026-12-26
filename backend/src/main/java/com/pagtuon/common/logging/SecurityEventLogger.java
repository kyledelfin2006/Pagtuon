package com.pagtuon.common.logging;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;

/**
 * Records security events for later investigation. Only ids, addresses and paths: never emails, passwords,
 * tokens, session ids or answers.
 */
@Component
public class SecurityEventLogger {

    private static final Logger log = LoggerFactory.getLogger(SecurityEventLogger.class);

    /** A successful log in. */
    public void loggedIn(long userId, HttpServletRequest request) {
        event(log.atInfo(), "login_succeeded", request).addKeyValue("userId", userId).log("Login succeeded");
    }

    /** A wrong email or password. The email is not recorded. */
    public void loginFailed(HttpServletRequest request) {
        event(log.atWarn(), "login_failed", request).log("Login failed");
    }

    /** A request refused by a rate limit. */
    public void rateLimited(HttpServletRequest request) {
        event(log.atWarn(), "rate_limited", request).log("Rate limit reached");
    }

    /** A request refused by the security rules. */
    public void accessDenied(HttpServletRequest request) {
        event(log.atWarn(), "access_denied", request).log("Access denied");
    }

    private static LoggingEventBuilder event(LoggingEventBuilder builder, String name, HttpServletRequest request) {
        return builder
                .addKeyValue("event", name)
                .addKeyValue("ip", request.getRemoteAddr())
                .addKeyValue("method", request.getMethod())
                .addKeyValue("path", request.getRequestURI());
    }
}
