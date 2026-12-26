package com.pagtuon.common.exception;

import com.pagtuon.common.dto.ApiError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every exception that leaves a controller into an {@link ApiError}. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** An expected failure: send its status, code and message. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleExpected(ApiException ex) {
        return ResponseEntity.status(ex.status()).body(new ApiError(ex.code(), ex.getMessage()));
    }

    /** Anything else: log the details and send a message that reveals none of them. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.internalServerError()
                .body(new ApiError("INTERNAL_ERROR", "Something went wrong on our side. Please try again."));
    }

    /** A request that fails validation: name one field and what is wrong with it. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // Only the first problem is reported.
        FieldError field = ex.getBindingResult().getFieldError();
        // For example: email must be a well-formed email address.
        String message = field == null
                ? "The request is not valid."
                : field.getField() + " " + field.getDefaultMessage() + ".";
        // Keep the status Spring chose.
        return new ResponseEntity<>(new ApiError("INVALID_REQUEST", message), headers, status);
    }

    /** Errors raised by Spring MVC itself: malformed JSON, unknown URL, wrong method and so on. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // The status as an enum, or null for a code it does not list.
        HttpStatus known = HttpStatus.resolve(status.value());
        // Our own wording, so that Spring's internal messages are not sent out.
        ApiError error = switch (known) {
            case BAD_REQUEST -> new ApiError("INVALID_REQUEST", "The request is not valid.");
            case NOT_FOUND -> new ApiError("NOT_FOUND", "There is nothing at this address.");
            case null -> new ApiError("REQUEST_FAILED", "The request could not be handled.");
            default -> new ApiError(known.name(), known.getReasonPhrase() + ".");
        };
        // Only server faults are worth a log entry; the rest are the caller's mistakes.
        if (status.is5xxServerError()) {
            log.error("Unexpected error", ex);
        }
        return new ResponseEntity<>(error, headers, status);
    }
}
