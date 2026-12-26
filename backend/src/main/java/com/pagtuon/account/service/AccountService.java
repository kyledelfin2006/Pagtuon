package com.pagtuon.account.service;

import com.pagtuon.account.dto.RegisterRequest;
import com.pagtuon.account.dto.UserView;
import com.pagtuon.account.repository.UserRepository;
import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.common.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers users, and finds them for Spring Security during log in. */
@Service
public class AccountService implements UserDetailsService {

    /** BCrypt ignores everything after 72 bytes, so longer passwords are refused instead of silently cut. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder passwords;

    AccountService(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Transactional
    public UserView register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw ApiException.badRequest("INVALID_REQUEST", "password is too long.");
        }
        String email = normalise(request.email());
        int inserted = users.insertIfAbsent(
                email, passwords.encode(request.password()), request.displayName().strip());
        if (inserted == 0) {
            throw ApiException.conflict("EMAIL_TAKEN", "An account with this email already exists.");
        }
        return loadUserByUsername(email).toView();
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUser loadUserByUsername(String email) {
        return users.findByEmail(normalise(email))
                .map(CurrentUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    public static String normalise(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
