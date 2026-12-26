package com.pagtuon.account.security;

import com.pagtuon.account.service.AccountService;
import com.pagtuon.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Slows down guessing one account's password from many addresses, which the per-IP limit cannot see. */
@Component
public class LoginAttemptLimiter {

    private final AttemptCounter failures;

    LoginAttemptLimiter(RateLimitProperties limits) {
        this.failures = new AttemptCounter(limits.failedLogins());
    }

    public void requireAllowed(String email) {
        if (failures.isExhausted(AccountService.normalise(email))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Too many attempts. Please wait and try again.");
        }
    }

    public void recordFailure(String email) {
        failures.tryAcquire(AccountService.normalise(email));
    }

    public void reset(String email) {
        failures.reset(AccountService.normalise(email));
    }
}
