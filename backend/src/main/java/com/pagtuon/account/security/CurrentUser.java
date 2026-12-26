package com.pagtuon.account.security;

import com.pagtuon.account.domain.Role;
import com.pagtuon.account.domain.User;
import com.pagtuon.account.dto.UserView;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The signed-in user, kept in the session. Controllers read the user id from here and nowhere else. */
public final class CurrentUser implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final long id;
    private final String email;
    private final String displayName;
    private final Role role;
    private String passwordHash;

    public CurrentUser(User user) {
        this.id = user.id();
        this.email = user.email();
        this.displayName = user.displayName();
        this.role = user.role();
        this.passwordHash = user.passwordHash();
    }

    public long id() {
        return id;
    }

    public UserView toView() {
        return new UserView(id, email, displayName, role);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** Called by Spring Security after the password check, so the hash is never stored in the session. */
    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    /** Keeps the email out of logs. */
    @Override
    public String toString() {
        return "CurrentUser[" + id + "]";
    }
}
