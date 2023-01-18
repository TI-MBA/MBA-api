package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.entities.Rehearsal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RehearsalRepository extends JpaRepository<Rehearsal, Integer> {
}
