package com.gabea.mbaapi.model.dto.impl;

import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import lombok.Data;

import java.time.Instant;

@Data
public class UserPropertiesDto extends User {

    private String email;
    private String name;
    private InstrumentEnum instrument;
    private SituationEnum situation;
    private boolean isActive;
    private boolean isAssociated;
    private Instant updatedAt;
}
