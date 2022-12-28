package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.entities.Payment;
import com.gabea.mbaapi.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    @Autowired
    private final PaymentRepository paymentRepository;

    private final UserService userService;

    public List<Payment> findPaymentsByUser(long userId) {
        userService.findUserAuthById(userId); //Throws exception in case it doesnt find the user
        return paymentRepository.findByUserId(userId);
    }

    public Payment findPaymentsById(int id) {
       return paymentRepository.findById(id).orElseThrow(IdNotFoundException::new);
    }

    public List<Payment> findPayments() {
        return paymentRepository.findAll();
    }

    public Payment createPayment(Payment payment) {
        if (payment.getCreatedAt() == null){
            payment.setCreatedAt(Instant.now());
            payment.setUpdatedAt(Instant.now());
        }
        return paymentRepository.save(payment);
    }

    public Payment updatePayment(Payment payment, int id) {
        Optional<Payment> paymentOptional = paymentRepository.findById(id);
        Payment oldPayment = paymentOptional.orElseThrow();
        oldPayment.setPaymentDate(payment.getPaymentDate());
        oldPayment.setPaymentValue(payment.getPaymentValue());
        oldPayment.setUpdatedAt(Instant.now());
        oldPayment.setObservation(payment.getObservation());
        oldPayment.setDate(payment.getDate());
        paymentRepository.save(oldPayment);
        return oldPayment;
    }

    public void deletePayment(int id) {
        Optional<Payment> paymentOptional = paymentRepository.findById(id);
        paymentRepository.delete(paymentOptional.orElseThrow());
    }
}
