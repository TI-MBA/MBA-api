package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.entities.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    List<Payment> findByUserPropertiesId(Integer id);
}
