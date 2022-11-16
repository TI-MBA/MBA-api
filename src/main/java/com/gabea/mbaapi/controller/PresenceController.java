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
@RequestMapping("/api/presence")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService presenceService;

    @GetMapping("/{id}")
    public ResponseEntity<Object> getPresenceById(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(presenceService.findById(id));
        } catch (NoUsersFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

    @GetMapping
    public ResponseEntity<List<Presence>> getAllPresences() {
        return ResponseEntity.ok(presenceService.findAll());
    }

    @GetMapping("/user/{user_id}")
    public ResponseEntity<Object> getPresenceByUserId(@PathVariable Integer user_id) {
        try {
            return ResponseEntity.ok(presenceService.findAllByUser(user_id));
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
            return ResponseEntity.ok(presenceService.create(presence));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> update(@RequestBody @Valid Presence presence, @PathVariable int id) {
        try {
            return ResponseEntity.ok(presenceService.update(presence, id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No User found");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable int id) {
        try {
            presenceService.delete(id);
            return ResponseEntity.ok("Deleted presence with id " + id);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No User found");
        }
    }
}


