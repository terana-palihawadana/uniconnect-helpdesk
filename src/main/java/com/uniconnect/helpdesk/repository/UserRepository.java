package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Basic finders
    User findByUsername(String username);
    User findByEmail(String email);
    List<User> findByRole(String role);
}
