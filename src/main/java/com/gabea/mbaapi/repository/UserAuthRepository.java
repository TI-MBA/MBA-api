package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.SimpleUserDto;
import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.dto.UserPresenceDto;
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

    @Query(value = "SELECT u.id, u.instrument, u.name\n" +
            "    FROM user_auth u left join presence p on u.id = p.user_auth_id where u.id not in\n" +
            "(\n" +
            "SELECT p2.user_auth_id from rehearsal\n" +
            "INNER JOIN presence p2 on rehearsal.id = p2.rehearsal_id\n" +
            "WHERE rehearsal_id = ?1\n" +
            ") GROUP BY u.id, u.email, u.name ORDER BY u.name ASC;",
            nativeQuery = true)
    Optional<List<SimpleUserDto>> findAllInnerJoinPresenceWhereIsNotOnRehearsal(int rehearsalId);

    @Query(value = "SELECT p.id as presenceId, u.id as userId, u.name as name, u.instrument as instrument, p.type as presenceType FROM user_auth u left outer join presence p on u.id = p.user_auth_id " +
            "WHERE rehearsal_id = ?1 ORDER BY u.name ASC;",
            nativeQuery = true)
    Optional<List<UserPresenceDto>> findAllInnerJoinPresenceWhereIsOnRehearsal(int rehearsalId);
}