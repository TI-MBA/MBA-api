package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.dto.PresenceDTO;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.enums.PresenceType;
import com.gabea.mbaapi.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;

import static com.gabea.mbaapi.model.dto.PresenceDTO.mapperPresenceToDTOList;

@RestController
@RequestMapping("/api/presence")
@RequiredArgsConstructor
public class PresenceController {

    @Value("${default.token}")
    private String DEFAULT_TOKEN;

    private final PresenceService presenceService;

    @GetMapping("/{id}")
    public ResponseEntity<Object> getPresenceById(@PathVariable Integer id) {
        try {
            Presence presence = presenceService.findById(id);
            PresenceDTO presenceDTO = PresenceDTO.mapperPresenceToDTO(presence);
            return ResponseEntity.ok(presenceDTO);
        } catch (IdNotFoundException e) {
            return ResponseEntity.badRequest().body("Could not find id");
        }
    }

    @GetMapping
    public ResponseEntity<List<PresenceDTO>> getAllPresences() {
        List<Presence> presenceList = presenceService.findAll();
        List<PresenceDTO> presenceDTOList = mapperPresenceToDTOList(presenceList);
        return ResponseEntity.ok(presenceDTOList);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Object> getPresenceByUserId(@PathVariable Integer userId) {
        try {
            List<PresenceDTO> presenceDTO = PresenceDTO.mapperPresenceToDTOList(presenceService.findAllByUser(userId));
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
    public ResponseEntity<Object> create(@RequestBody @Valid Presence presence) {
        try {
            Presence newPresence = presenceService.create(presence);
            return ResponseEntity.ok(newPresence);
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
    public ResponseEntity<Object> delete(@PathVariable int id, @RequestHeader(value="token") String token) {
        if (token.equals(DEFAULT_TOKEN)) {
            try {
                presenceService.delete(id);
                return ResponseEntity.ok("Deleted presence with id " + id);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body("No User found");
            }
        } else {
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }
    }
}


