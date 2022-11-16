package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
public class PresenceDTO {

    private int id;
    private PresenceType presenceType;
    private String rehearsalDate;
    private String userName;

    public PresenceDTO(int id, PresenceType type, String date, String name) {
    }

    public static PresenceDTO mapperPresenceToDTO(Presence presence) {
        return new PresenceDTO(presence.getId(), presence.getType(), presence.getRehearsal().getDate(), presence.getUser().getName());
    }

    public static List<PresenceDTO> mapperPresenceToDTOList(List<Presence> presences) {
        List<PresenceDTO> presenceDTOList = new ArrayList<>();
        presences.stream().map(presence -> presenceDTOList.add(new PresenceDTO(presence.getId(), presence.getType(), presence.getRehearsal().getDate(), presence.getUser().getName())));
        return presenceDTOList;
    }
}
