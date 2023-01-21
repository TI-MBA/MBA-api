package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.dto.PresenceDto;
import com.gabea.mbaapi.model.dto.SimpleUserDto;
import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.entities.Rehearsal;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.PresenceType;
import com.gabea.mbaapi.repository.PresenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PresenceService {

    private final PresenceRepository presenceRepository;
    private final UserService userService;
    private final RehearsalService rehearsalService;

    public List<PresenceDto> findAll() {
        return presenceRepository.findAllPresences();
    }

    public List<PresenceDto> findAllByUser(long userId) {
        return presenceRepository.findByUserId(userId).orElseThrow();
    }

    public PresenceDto findById(int id) {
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
        try {
            Presence presence = presenceRepository.getById(id);
            presence.setType(newPresence.getType());
            presence.setRehearsal(newPresence.getRehearsal());
            presence.setUser(newPresence.getUser());

            return presenceRepository.save(presence);
        } catch (Exception e) {
            throw new IdNotFoundException();
        }
    }

    public void delete(int id) {
        try {
            Presence presence = presenceRepository.getById(id);
            presenceRepository.delete(presence);
        } catch (Exception e) {
            throw new IdNotFoundException();
        }

    }

    public List<Presence> saveAllAbsentPresences(int rehearsalId, PresenceType presenceType) {
        List<SimpleUserDto> userDtoList = userService.findAllUsersWithNoPresenceOnRehearsal(rehearsalId);
        List<Presence> presenceList = new ArrayList<>();
        List<User> userList = userDtoList.stream().map(user -> userService.findUserAuthById(user.getId())).collect(Collectors.toList());
        Rehearsal rehearsal = rehearsalService.findById(rehearsalId);
        userList.forEach(user -> presenceList.add(new Presence(presenceType, rehearsal,  user)));
        return presenceRepository.saveAll(presenceList);
    }


}
