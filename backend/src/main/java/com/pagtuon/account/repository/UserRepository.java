package com.pagtuon.account.repository;

import com.pagtuon.account.domain.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findById(Long id);

    /**
     * Returns 0 when the email is taken. The unique constraint decides, so two simultaneous registrations
     * cannot both succeed. The role is left out on purpose: the database default is USER.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO users (email, password_hash, display_name) VALUES (:email, :passwordHash, :displayName)
            ON CONFLICT (email) DO NOTHING""")
    int insertIfAbsent(String email, String passwordHash, String displayName);

    /** Only for {@link DemoUsers}. Registration must never choose a role. */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO users (email, password_hash, display_name, role)
            VALUES (:email, :passwordHash, :displayName, :role)
            ON CONFLICT (email) DO NOTHING""")
    int insertWithRoleIfAbsent(String email, String passwordHash, String displayName, String role);
}
