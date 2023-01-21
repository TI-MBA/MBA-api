package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.model.dto.impl.UserPresenceCountDtoImpl;
import com.gabea.mbaapi.model.dto.impl.GeneralRehearsalCount;
import com.gabea.mbaapi.model.dto.GeneralRehearsalCountQuery;
import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.entities.Rehearsal;
import com.gabea.mbaapi.repository.RehearsalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RehearsalService {

    private final RehearsalRepository rehearsalRepository;
    private final RehearsalInformationService rehearsalInformationService;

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

    public GeneralRehearsalCount findRehearsalCount(Date initialDate, Date finalDate, int percentage) {
        GeneralRehearsalCountQuery totalCountQuery = rehearsalRepository.countRehearsals(initialDate, finalDate);
        int totalCount = totalCountQuery.getTotalRehearsalCount();
        int requiredPresences = (totalCount * percentage) / 100;
        List<UserPresenceCountDto> userPresenceCountDtos = rehearsalInformationService.findAllUsersWithPresenceCount(initialDate, finalDate);
        List<UserPresenceCountDtoImpl> userCount = getUserCount(requiredPresences, userPresenceCountDtos);

        return new GeneralRehearsalCount(totalCount, requiredPresences, userCount);
    }

    private List<UserPresenceCountDtoImpl> getUserCount(int requiredPresences, List<UserPresenceCountDto> userPresenceCountDtos) {
        List<UserPresenceCountDtoImpl> presencesCount = new ArrayList<>();
        userPresenceCountDtos.forEach(current -> {
            boolean isAble = current.getPresenceCount() >= requiredPresences;
            int missingRehearsals = requiredPresences - current.getPresenceCount();
            missingRehearsals = Math.max(missingRehearsals, 0);
            presencesCount.add(new UserPresenceCountDtoImpl(current.getName(), current.getInstrument(), current.getPresenceCount(),
                    current.getObservationCount(), current.getAbsentCount(), isAble, missingRehearsals));
        });
        return presencesCount;
    }
}
