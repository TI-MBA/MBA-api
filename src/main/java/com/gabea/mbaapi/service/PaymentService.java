package com.gabea.mbaapi.service;

import com.gabea.mbaapi.model.entities.Payment;
import com.gabea.mbaapi.model.entities.UserProperties;
import com.gabea.mbaapi.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PaymentService {

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    UserPropertiesService userPropertiesService;

    public Optional<List<Payment>> findPaymentsByUser(Integer userId) {
        Optional<UserProperties> userOptional = userPropertiesService.findById(userId);
        if (userOptional.isPresent()) {
            return Optional.of(paymentRepository.findByUserPropertiesId(userId));
        } else {
            return Optional.empty();
        }
    }

    public List<Payment> findPayments() {
        return paymentRepository.findAll();
    }
}
