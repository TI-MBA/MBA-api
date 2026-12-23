package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.PresenceDto;
import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.entities.Rehearsal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface PresenceRepository extends JpaRepository<Presence, Integer> {

    @Query(value = "SELECT presence.id as id, presence.type as type, ua.name as userName, to_char(r.date at time zone 'UTC', 'yyyy-MM-dd\"T\"HH:mm:ss.SSS') as rehearsalDate FROM presence " +
            "inner join rehearsal r on r.id = presence.rehearsal_id " +
            "inner join user_auth ua on presence.user_auth_id = ua.id ORDER BY rehearsalDate DESC",
            nativeQuery = true)
    List<PresenceDto> findAllPresences();

    @Query(value = "SELECT presence.id as id, presence.type as type, ua.name as userName, to_char(r.date at time zone 'UTC', 'yyyy-MM-dd\"T\"HH:mm:ss.SSS') as rehearsalDate FROM presence " +
            "inner join rehearsal r on r.id = presence.rehearsal_id " +
            "inner join user_auth ua on presence.user_auth_id = ua.id " +
            "WHERE ua.id = ?1 ORDER BY rehearsalDate DESC",
            nativeQuery = true)
    Optional<List<PresenceDto>> findByUserId(long integer);

    @Query(value = "SELECT presence.id as id, presence.type as type, ua.name as userName, to_char(r.date at time zone 'UTC', 'yyyy-MM-dd\"T\"HH:mm:ss.SSS') as rehearsalDate FROM presence " +
            "inner join rehearsal r on r.id = presence.rehearsal_id " +
            "inner join user_auth ua on presence.user_auth_id = ua.id " +
            "WHERE presence.id = ?1",
            nativeQuery = true)
    Optional<PresenceDto> findById(int id);

    @Query(value = "SELECT * FROM presence p inner join rehearsal r on presence.rehearsal_id = r.id",
    nativeQuery = true)
    List<Presence> findAllInnerJoinRehearsal();

    @Query("SELECT u.name AS name, u.instrument AS instrument, " +
            "SUM(CASE WHEN p.type = com.gabea.mbaapi.model.enums.PresenceType.PRESENT THEN 1 ELSE 0 END) AS presenceCount, " +
            "SUM(CASE WHEN p.type = com.gabea.mbaapi.model.enums.PresenceType.ABSENT THEN 1 ELSE 0 END) AS absentCount, " +
            "SUM(CASE WHEN p.type = com.gabea.mbaapi.model.enums.PresenceType.OBSERVATION THEN 1 ELSE 0 END) AS observationCount " +
            "FROM Presence p JOIN p.user u JOIN p.rehearsal r " +
            "WHERE r.date >= :initialDate AND r.date <= :finalDate " +
            "GROUP BY u.id, u.name, u.instrument ORDER BY u.name")
    List<UserPresenceCountDto> countPresencesByUser(@Param("initialDate") Date initialDate, @Param("finalDate") Date finalDate);
}
