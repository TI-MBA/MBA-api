package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.GeneralRehearsalCountQuery;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.entities.Rehearsal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface RehearsalRepository extends JpaRepository<Rehearsal, Integer> {

    @Query(value = "SELECT count(*) as totalRehearsalCount from rehearsal r where r.date >= ?1  AND r.date <= ?2",
            nativeQuery = true)
    GeneralRehearsalCountQuery countRehearsals(Date initialDate, Date finalDate);
}
