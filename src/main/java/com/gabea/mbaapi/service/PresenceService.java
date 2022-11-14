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

    private final PresenceRepository rollCallRepository;

    public List<Presence> findAll() {
        return rollCallRepository.findAll();
    }

    public List<Presence> findAllByUser(long userId) {
        return rollCallRepository.findByUserId(userId).orElseThrow();
    }

    public Presence findById(int id) {
        return rollCallRepository.findById(id).orElseThrow(IdNotFoundException::new);
    }

//    public List<RollCall> findAllWithRehearsals(int userId) {
//        return rollCallRepository.findAllByRehearsalAndUser(userId);
//    }

    public Presence create(Presence presence) {
        return rollCallRepository.save(presence);
    }

    public Presence update(Presence newPresence, int id) {
        Presence presence = findById(id);
        presence.setRehearsal(newPresence.getRehearsal());
        presence.setUser(newPresence.getUser());

        return rollCallRepository.save(presence);
    }

    public void delete(int id) {
        Presence presence = findById(id);
        rollCallRepository.delete(presence);
    }
}
