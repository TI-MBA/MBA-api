package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserAuthRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Boolean existsByEmail(String email);

    @Query("SELECT u from User u WHERE (:status is null or u.isActive = :status) ORDER BY u.name ASC ")
    List<User> findActiveUsers(@Param("status") Boolean isActive);
}
