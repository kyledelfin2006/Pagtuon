package com.pagtuon.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Refuses large bodies before any of the body is read. No request in this API needs more than a few hundred bytes. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class BodySizeFilter extends OncePerRequestFilter {

    static final long MAX_BYTES = 64 * 1024;

    private final ApiErrorWriter errors;

    BodySizeFilter(ApiErrorWriter errors) {
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > MAX_BYTES) {
            errors.write(response, HttpStatus.CONTENT_TOO_LARGE, "BODY_TOO_LARGE", "The request is too large.");
        } else if (request.getHeader(HttpHeaders.TRANSFER_ENCODING) != null) {
            // A chunked body does not announce its size, so it could not be checked above.
            errors.write(response, HttpStatus.LENGTH_REQUIRED, "LENGTH_REQUIRED", "The request must state its length.");
        } else {
            chain.doFilter(request, response);
        }
    }
}
