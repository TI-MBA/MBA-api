package com.gabea.mbaapi.model.dto.impl;

import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class GeneralRehearsalCount {

    private int totalRehearsalCount;
    private int requiredRehearsalCount;
    private List<UserPresenceCountDtoImpl> userCountDtos;
}
