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

    @Query(value = "SELECT * FROM user_auth left outer join presence p on user_auth.id = p.user_auth_id " +
            "WHERE rehearsal_id != ?1 OR rehearsal_id IS NULL ORDER BY user_auth.name ASC;",
            nativeQuery = true)
    Optional<List<User>> findAllInnerJoinPresenceWhereIsNotOnRehearsal(int rehearsalId);

    @Query(value = "SELECT * FROM user_auth left outer join presence p on user_auth.id = p.user_auth_id " +
            "WHERE rehearsal_id = ?1 ORDER BY user_auth.name ASC;",
            nativeQuery = true)
    Optional<List<User>> findAllInnerJoinPresenceWhereIsOnRehearsal(int rehearsalId);
}

