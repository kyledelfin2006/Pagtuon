package com.pagtuon.account.service;

import com.pagtuon.account.domain.User;
import com.pagtuon.account.dto.ProfileView;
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

    /**
     * Creates an account with the USER role.
     *
     * @return the new user
     * @throws ApiException 400 if the password is too long in bytes, 409 if the email is taken
     */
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

    /** The account of a signed-in user. */
    @Transactional(readOnly = true)
    public ProfileView profile(long userId) {
        User user = users.findById(userId).orElseThrow();
        return new ProfileView(user.displayName(), user.email(), user.role(), user.createdAt());
    }

    /**
     * Used by Spring Security during log in.
     *
     * @throws UsernameNotFoundException if no account has this email
     */
    @Override
    @Transactional(readOnly = true)
    public CurrentUser loadUserByUsername(String email) {
        return users.findByEmail(normalise(email))
                .map(CurrentUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    /** The form in which emails are stored and compared: trimmed and lower case. */
    public static String normalise(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
