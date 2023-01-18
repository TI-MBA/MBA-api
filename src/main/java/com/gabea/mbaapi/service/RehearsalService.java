package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.entities.Rehearsal;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.repository.RehearsalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RehearsalService {

    private final RehearsalRepository rehearsalRepository;

    public List<Rehearsal> findAll() {
        return rehearsalRepository.findAll();
    }

    public Rehearsal findById(int id) {
        return rehearsalRepository.findById(id).orElseThrow(IdNotFoundException::new);
    }

    public Rehearsal create(Rehearsal rehearsal) {
        return rehearsalRepository.save(rehearsal);
    }

    public Rehearsal update(Rehearsal newRehearsal, int id) {
        Rehearsal rehearsal = findById(id);
        rehearsal.setDate(newRehearsal.getDate());
        rehearsal.setPresenceList(newRehearsal.getPresenceList());

        rehearsalRepository.save(rehearsal);
        return rehearsal;
    }

    public void delete(int id) {
        Rehearsal rehearsal = findById(id);
        rehearsalRepository.delete(rehearsal);
    }
}
