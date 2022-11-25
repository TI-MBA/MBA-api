package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.entities.Payment;
import com.gabea.mbaapi.model.entities.Rehearsal;
import com.gabea.mbaapi.model.response.PaymentResponse;
import com.gabea.mbaapi.service.RehearsalService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/rehearsal")
@RequiredArgsConstructor
public class RehearsalController {

    @Value("${default.token}")
    private String DEFAULT_TOKEN;
    private final RehearsalService rehearsalService;

    @GetMapping("/{id}")
    public ResponseEntity<Object> getRehearsalById(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(rehearsalService.findById(id));
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Id not found");
        }

    }

    @GetMapping
    public ResponseEntity<List<Rehearsal>> getAllRehearsal() {
        return ResponseEntity.ok(rehearsalService.findAll());
    }

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody @Valid Rehearsal rehearsal) {
        try {
            return ResponseEntity.ok(rehearsalService.create(rehearsal));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> update(@RequestBody @Valid Rehearsal rehearsal, @PathVariable int id) {
        try {
            return ResponseEntity.ok(rehearsalService.update(rehearsal, id));
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Id not found");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable int id,  @RequestHeader(value="token") String token) {
        if (token.equals(DEFAULT_TOKEN)) {
            try {
                rehearsalService.delete(id);
                return ResponseEntity.ok("Deleted rehearsal with id " + id);
            } catch (IdNotFoundException e) {
                return ResponseEntity.badRequest().body("Id not found");
            }
        } else {
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }

    }
}
