package com.pagtuon.account.service;

import com.pagtuon.account.domain.Role;
import com.pagtuon.account.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates one account for each role when the application starts, for trying it out locally. The passwords are
 * in the README, so this is off unless DEMO_USERS=true and must stay off anywhere other people can reach.
 */
@Component
@ConditionalOnBooleanProperty("pagtuon.demo-users.enabled")
public class DemoUsers implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUsers.class);

    private final UserRepository users;
    private final PasswordEncoder passwords;

    DemoUsers(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        create("learner@pagtuon.test", "demo-learner", "Demo Learner", Role.USER);
        create("admin@pagtuon.test", "demo-admin", "Demo Admin", Role.ADMIN);
        log.warn("Demo users are enabled. Their passwords are public, so use this only on your own computer.");
    }

    private void create(String email, String password, String displayName, Role role) {
        if (users.findByEmail(email).isEmpty()) {
            users.insertWithRoleIfAbsent(email, passwords.encode(password), displayName, role.name());
        }
    }
}
