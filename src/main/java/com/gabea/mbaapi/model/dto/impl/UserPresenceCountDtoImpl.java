package com.gabea.mbaapi.model.dto.impl;

import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserPresenceCountDtoImpl implements UserPresenceCountDto {
    private String name;
    private InstrumentEnum instrument;
    private int presenceCount;
    private  int observationCount;
    private int absentCount;
    private boolean isAble;
    private int missingRehearsal;

}
