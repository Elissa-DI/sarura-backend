package com.sarura.user_management.repository;

import com.sarura.user_management.entities.Role;
import com.sarura.user_management.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);


    @Query(
            value = "SELECT u FROM User u " +
                    "WHERE (lower(u.email) LIKE ( '%' || lower(:queryText) || '%'))" +
                    "OR (lower(u.fullName) LIKE ('%' || lower(:queryText) || '%'))")
    Page<User> searchUser(Pageable pageable, String queryText);


    Page<User> findUserByRole(Pageable pageable, Role role);

}
