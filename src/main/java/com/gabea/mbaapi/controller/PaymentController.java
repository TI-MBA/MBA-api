package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.model.response.PaymentResponse;
import com.gabea.mbaapi.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payment")
@Secured({"ROLE_USER", "ROLE_ADMIN"})
public class PaymentController {

    @Autowired
    PaymentService paymentService;

    @GetMapping("/{userId}")
    public ResponseEntity<PaymentResponse> getPaymentsByUser(@PathVariable Integer userId) {
       return paymentService.findPaymentsByUser(userId).map(payments -> ResponseEntity.ok(PaymentResponse.success(payments)))
                .orElse(new ResponseEntity<PaymentResponse>(PaymentResponse.personalizedResponse(null, 204, "No content"), HttpStatus.NO_CONTENT));
    }

    @GetMapping
    public ResponseEntity<PaymentResponse> getPayments() {
        return ResponseEntity.ok(PaymentResponse.success(paymentService.findPayments()));
    }
}
