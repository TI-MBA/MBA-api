package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.repository.PresenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PresenceService {

    private final PresenceRepository presenceRepository;
    private final UserService userService;

    public List<Presence> findAll() {
        return presenceRepository.findAll();
    }

    public List<Presence> findAllByUser(long userId) {
        return presenceRepository.findByUserId(userId).orElseThrow();
    }

    public Presence findById(int id) {
        return presenceRepository.findById(id).orElseThrow(IdNotFoundException::new);
    }

//    public List<RollCall> findAllWithRehearsals(int userId) {
//        return rollCallRepository.findAllByRehearsalAndUser(userId);
//    }

    public Presence create(Presence presence) {
        userService.findUserAuthById(presence.getUser().getId());
        return presenceRepository.save(presence);
    }

    public Presence update(Presence newPresence, int id) {
        Presence presence = findById(id);
        presence.setRehearsal(newPresence.getRehearsal());
        presence.setUser(newPresence.getUser());

        return presenceRepository.save(presence);
    }

    public void delete(int id) {
        Presence presence = findById(id);
        presenceRepository.delete(presence);
    }
}
