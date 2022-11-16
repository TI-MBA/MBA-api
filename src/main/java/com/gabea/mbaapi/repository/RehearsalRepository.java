package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.entities.Rehearsal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RehearsalRepository extends JpaRepository<Rehearsal, Integer> {
}
