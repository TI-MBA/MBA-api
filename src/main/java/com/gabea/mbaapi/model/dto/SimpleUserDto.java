package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.enums.InstrumentEnum;

public interface SimpleUserDto {
    int getId();
    String getName();
    InstrumentEnum getInstrument();
}
