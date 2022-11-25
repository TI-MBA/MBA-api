package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.entities.Payment;
import com.gabea.mbaapi.model.response.PaymentResponse;
import com.gabea.mbaapi.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;


@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    @Value("${default.token}")
    private String DEFAULT_TOKEN;

    private final PaymentService paymentService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<Object> getPaymentsByUser(@PathVariable Integer userId) {
        try {
            return ResponseEntity.ok(paymentService.findPaymentsByUser(userId));
        } catch (NoUsersFoundException e) {
            return ResponseEntity.badRequest().body("Could not find User");
        }

    }

    @GetMapping
    public ResponseEntity<PaymentResponse> getPayments() {
        return ResponseEntity.ok(PaymentResponse.success(paymentService.findPayments()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getPaymentsByUId(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(paymentService.findPaymentsById(id));
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Could not find Id");
        }

    }

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody @Valid Payment payment) {
        try {
            return ResponseEntity.ok(paymentService.createPayment(payment));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> update(@RequestBody @Valid Payment payment, @PathVariable int id) {
        try {
            return ResponseEntity.ok(paymentService.updatePayment(payment, id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No User found");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable int id, @RequestHeader(value="token") String token) {
        if (token.equals(DEFAULT_TOKEN)) {
            try {
                paymentService.deletePayment(id);
                return ResponseEntity.ok("Deleted payment with id " + id);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body("No User found");
            }
        } else {
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }
    }
}
