package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/rollcall")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService rollCallService;

    @GetMapping("/{id}")
    public ResponseEntity<Object> getRollCallById(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(rollCallService.findById(id));
        } catch (NoUsersFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

    @GetMapping
    public ResponseEntity<List<Presence>> getAllRehearsal() {
        return ResponseEntity.ok(rollCallService.findAll());
    }

    @GetMapping("/{user_id}")
    public ResponseEntity<Object> getRollCallByUserId(@PathVariable Integer user_id) {
        try {
            return ResponseEntity.ok(rollCallService.findAllByUser(user_id));
        } catch (NoUsersFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

//    @GetMapping("/rehearsal/{user_id}")
//    public ResponseEntity<Object> getRollCallByRehearsalAndUserId(@PathVariable Integer user_id) {
//        try {
//            return ResponseEntity.ok(rollCallService.findAllWithRehearsals(user_id));
//        } catch (NoUsersFoundException e) {
//            return ResponseEntity.badRequest().body("Could not find id");
//        }
//    }

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody @Valid Presence presence) {
        try {
            return ResponseEntity.ok(rollCallService.create(presence));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> update(@RequestBody @Valid Presence presence, @PathVariable int id) {
        try {
            return ResponseEntity.ok(rollCallService.update(presence, id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No User found");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable int id) {
        try {
            rollCallService.delete(id);
            return ResponseEntity.ok("Deleted roll call with id " + id);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No User found");
        }
    }
}


