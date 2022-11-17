package com.gabea.mbaapi.repository;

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

    Optional<List<Presence>> findByUserId(long integer);

    Optional<Rehearsal> findByRehearsalId(int id);

    @Query(value = "SELECT * FROM presence inner join rehearsal r on presence.rehearsal_id = r.id",
    nativeQuery = true)
    List<Presence> findAllInnerJoinRehearsal();
}
