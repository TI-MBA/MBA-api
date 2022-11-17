package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PresenceDTO {

    private int id;
    private PresenceType presenceType;
    private String rehearsalDate;
    private String userName;

    public static PresenceDTO mapperPresenceToDTO(Presence presence) {
        return new PresenceDTO(presence.getId(), presence.getType(), presence.getRehearsal().getDate(), presence.getUser().getName());
    }

    public static List<PresenceDTO> mapperPresenceToDTOList(List<Presence> presences) {
        List<PresenceDTO> presenceDTOList;
        presenceDTOList = presences.stream().map(presence -> new PresenceDTO(presence.getId(), presence.getType(), presence.getRehearsal().getDate(), presence.getUser().getName())).collect(Collectors.toList());
        return presenceDTOList;
    }
}
