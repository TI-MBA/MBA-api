package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.PresenceType;

public interface UserPresenceDto {
    int getPresenceId();
    int getUserId();
    String getName();
    InstrumentEnum getInstrument();
    PresenceType getPresenceType();
}
