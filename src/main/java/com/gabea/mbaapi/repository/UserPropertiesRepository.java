package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.entities.UserProperties;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserPropertiesRepository extends JpaRepository<UserProperties, Integer> {
    @Query("SELECT u from UserProperties u WHERE (:status is null or u.isActive = :status) ORDER BY u.name ASC ")
    Optional<List<UserProperties>> findUsers(@Param("status") Boolean isActive);

    Optional<UserProperties> findUserPropertiesByUserAuth_Id(long userAuthId);
}
