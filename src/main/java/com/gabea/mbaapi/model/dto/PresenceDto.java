package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public interface PresenceDto {

    int getId();
    PresenceType getType();
    Date getRehearsalDate();
    String getUserName();
}
