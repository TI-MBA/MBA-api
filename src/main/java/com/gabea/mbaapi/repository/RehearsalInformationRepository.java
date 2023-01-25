package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.entities.RehearsalInformation;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import javax.transaction.Transactional;
import java.util.Date;
import java.util.List;

@Repository
@Transactional
public interface RehearsalInformationRepository extends JpaRepository<RehearsalInformation, Integer> {

    @Query(value = "select distinct user_id, instrument, name,\n" +
            "       sum(CASE WHEN type = 0 THEN 1 ELSE 0 END) as presenceCount,\n" +
            "       sum(CASE WHEN type = 1 THEN 1 ELSE 0 END) as absentCount,\n" +
            "       sum(CASE WHEN type = 2 THEN 1 ELSE 0 END) as observationCount\n" +
            "from joinedRehearsalInformation\n" +
            "where date  >= ?1 and date <= ?2\n" +
            "group by user_id, instrument, name order by name;", nativeQuery = true)
    List<UserPresenceCountDto> findAllUsersWithPresenceCount(Date initialDate, Date finalDate);
}
