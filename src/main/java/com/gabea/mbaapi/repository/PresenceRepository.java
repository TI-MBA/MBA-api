package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.PresenceDto;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.entities.Rehearsal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PresenceRepository extends JpaRepository<Presence, Integer> {

//    List<RollCall> findAllByRehearsalAndUser(@Param("user") int userAuthId);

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
}
