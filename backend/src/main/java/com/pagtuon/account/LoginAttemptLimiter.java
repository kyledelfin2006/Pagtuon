package com.pagtuon.account;

import com.pagtuon.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Slows down guessing one account's password from many addresses, which the per-IP limit cannot see. */
@Component
class LoginAttemptLimiter {

    private final AttemptCounter failures;

    LoginAttemptLimiter(RateLimitProperties limits) {
        this.failures = new AttemptCounter(limits.failedLogins());
    }

    void requireAllowed(String email) {
        if (failures.isExhausted(AccountService.normalise(email))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Too many attempts. Please wait and try again.");
        }
    }

    void recordFailure(String email) {
        failures.tryAcquire(AccountService.normalise(email));
    }

    void reset(String email) {
        failures.reset(AccountService.normalise(email));
    }
}
