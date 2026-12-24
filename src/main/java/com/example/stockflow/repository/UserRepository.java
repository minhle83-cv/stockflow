package com.example.stockflow.repository;

import com.example.stockflow.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Boolean existsByUsername(String username);
    Boolean existsByEmail(String email);

    @Query("""
            select u from User u where (:active is null or u.isActive = :active)
              and (:role is null or exists (select r.id from User x join x.roles r where x = u and r.name = :role))
              and (:search is null or lower(u.username) like lower(concat('%', :search, '%'))
                   or lower(u.email) like lower(concat('%', :search, '%'))
                   or lower(u.fullName) like lower(concat('%', :search, '%')))
            """)
    Page<User> search(String search, Boolean active, String role, Pageable pageable);
}