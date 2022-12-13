package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.entities.Rehearsal;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.PresenceType;
import com.gabea.mbaapi.repository.PresenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PresenceService {

    private final PresenceRepository presenceRepository;
    private final UserService userService;
    private final RehearsalService rehearsalService;

    public List<Presence> findAll() {
        return presenceRepository.findAll(Sort.by(Sort.Direction.ASC, "rehearsalDate", "UserName"));
    }

    public List<Presence> findAllByUser(long userId) {
        return presenceRepository.findByUserId(userId).orElseThrow();
    }

    public Presence findById(int id) {
        return presenceRepository.findById(id).orElseThrow(IdNotFoundException::new);
    }

    public List<Presence> findAllWithRehearsals() {
        return presenceRepository.findAllInnerJoinRehearsal();
    }

    public Presence create(Presence presence) {
        userService.findUserAuthById(presence.getUser().getId());
        return presenceRepository.save(presence);
    }

    public Presence update(Presence newPresence, int id) {
        Presence presence = findById(id);
        presence.setType(newPresence.getType());
        presence.setRehearsal(newPresence.getRehearsal());
        presence.setUser(newPresence.getUser());

        return presenceRepository.save(presence);
    }

    public void delete(int id) {
        Presence presence = findById(id);
        presenceRepository.delete(presence);
    }

    public List<Presence> saveAllAbsentPresences(int rehearsalId, PresenceType presenceType) {
        List<User> userList = userService.findAllUsersWithNoPresenceOnRehearsal(rehearsalId);
        List<Presence> presenceList = new ArrayList<>();
        Rehearsal rehearsal = rehearsalService.findById(rehearsalId);
        userList.forEach(user -> presenceList.add(new Presence(presenceType, rehearsal,  user)));
        return presenceRepository.saveAll(presenceList);
    }
}
