package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Basic finders
    User findByUsername(String username);
    User findByEmail(String email);
    List<User> findByRole(String role);
    long countByRole(String role);
    boolean existsByRole(String role);

    // Admin search by name, email or role
    @Query("SELECT u FROM User u WHERE LOWER(u.username) LIKE LOWER(CONCAT('%', :text, '%')) "
            + "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :text, '%')) OR LOWER(u.role) LIKE LOWER(CONCAT('%', :text, '%'))")
    List<User> search(@Param("text") String text);
}
