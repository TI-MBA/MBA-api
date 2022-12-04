package com.gabea.mbaapi.model.dto;

import com.gabea.mbaapi.model.entities.Presence;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PresenceDto {

    private int id;
    private PresenceType presenceType;
    private String rehearsalDate;
    private String userName;

    public static PresenceDto mapperPresenceToDTO(Presence presence) {
        return new PresenceDto(presence.getId(), presence.getType(), presence.getRehearsal().getDate(), presence.getUser().getName());
    }

    public static List<PresenceDto> mapperPresenceToDTOList(List<Presence> presences) {
        List<PresenceDto> presenceDtoList;
        presenceDtoList = presences.stream().map(presence -> new PresenceDto(presence.getId(), presence.getType(), presence.getRehearsal().getDate(), presence.getUser().getName())).collect(Collectors.toList());
        return presenceDtoList;
    }
}
