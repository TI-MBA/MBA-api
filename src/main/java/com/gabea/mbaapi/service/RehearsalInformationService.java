package com.gabea.mbaapi.service;

import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.repository.RehearsalInformationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RehearsalInformationService {

    private final RehearsalInformationRepository informationRepository;

    public List<UserPresenceCountDto> findAllUsersWithPresenceCount(Date initialDate, Date finalDate) {
        return informationRepository.findAllUsersWithPresenceCount(initialDate, finalDate);
    }
}
