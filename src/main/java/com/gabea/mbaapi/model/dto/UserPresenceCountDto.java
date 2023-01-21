package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.enums.InstrumentEnum;

public interface UserPresenceCountDto {
    String getName();
    InstrumentEnum getInstrument();
    int getPresenceCount();
    int getObservationCount();
    int getAbsentCount();
}
