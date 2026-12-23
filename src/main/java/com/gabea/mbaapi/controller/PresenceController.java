package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.dto.PresenceDto;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.enums.PresenceType;
import com.gabea.mbaapi.service.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;


@RestController
@RequestMapping("/api/presence")
@RequiredArgsConstructor
@Slf4j
public class PresenceController {

    private final PresenceService presenceService;

    @GetMapping("/{id}")
    public ResponseEntity<Object> getPresenceById(@PathVariable Integer id) {
        try {
            PresenceDto presence = presenceService.findById(id);
            return ResponseEntity.ok(presence);
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

    @GetMapping
    public ResponseEntity<List<PresenceDto>> getAllPresences() {
        List<PresenceDto> presenceDtoList = presenceService.findAll();
        return ResponseEntity.ok(presenceDtoList);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Object> getPresenceByUserId(@PathVariable Integer userId) {
        try {
            List<PresenceDto> presenceDTO = presenceService.findAllByUser(userId);
            return ResponseEntity.ok(presenceDTO);
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

    @PostMapping("/absentRehearsal/{rehearsalId}")
    public ResponseEntity<Object> getRollCallByRehearsalAndUserId(@PathVariable Integer rehearsalId) {
        try {
            return ResponseEntity.ok(presenceService.saveAllAbsentPresences(rehearsalId, PresenceType.ABSENT));
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody Presence presence) {
        try {
            Presence newPresence = presenceService.create(presence);
            return ResponseEntity.ok(newPresence);
        } catch (Exception e) {
            log.error(e.getMessage());
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> update(@RequestBody @Valid Presence presence, @PathVariable int id) {
        try {
            return ResponseEntity.ok(presenceService.update(presence, id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No Presence found");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable int id) {
        try {
            presenceService.delete(id);
            return ResponseEntity.ok("Deleted presence with id " + id);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("No Presence found");
        }
    }
}


