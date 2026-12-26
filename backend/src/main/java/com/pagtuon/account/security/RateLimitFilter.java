package com.pagtuon.account.security;

import com.pagtuon.common.logging.SecurityEventLogger;
import com.pagtuon.common.web.ApiErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limits log in and registration per IP address. Not a bean: {@link SecurityConfig} places it in the security
 * chain, and a bean would also be registered a second time outside of it.
 */
class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, AttemptCounter> counterByPath;
    private final Map<String, String> retryAfterByPath;
    private final ApiErrorWriter errors;
    private final SecurityEventLogger events;

    RateLimitFilter(RateLimitProperties limits, ApiErrorWriter errors, SecurityEventLogger events) {
        this.counterByPath = Map.of(
                SecurityConfig.LOGIN, new AttemptCounter(limits.login()),
                SecurityConfig.REGISTER, new AttemptCounter(limits.registration()));
        this.retryAfterByPath = Map.of(
                SecurityConfig.LOGIN, String.valueOf(limits.login().window().toSeconds()),
                SecurityConfig.REGISTER, String.valueOf(limits.registration().window().toSeconds()));
        this.errors = errors;
        this.events = events;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        AttemptCounter counter = request.getMethod().equals("POST")
                ? counterByPath.get(request.getServletPath())
                : null;
        if (counter == null || counter.tryAcquire(request.getRemoteAddr())) {
            chain.doFilter(request, response);
            return;
        }
        events.rateLimited(request);
        response.setHeader(HttpHeaders.RETRY_AFTER, retryAfterByPath.get(request.getServletPath()));
        errors.write(response, HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                "Too many attempts. Please wait and try again.");
    }
}
