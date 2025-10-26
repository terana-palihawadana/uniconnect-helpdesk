package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Basic finders
    User findByUsername(String username);
    User findByEmail(String email);
    List<User> findByRole(String role);

    // Used for auto-assignment (Round Robin)
    // Ensures only staff users are used for automated assignment
    @Query("SELECT u.id FROM User u WHERE u.role = 'ACADEMIC'")
    List<Integer> findActiveStaffIds();
}
