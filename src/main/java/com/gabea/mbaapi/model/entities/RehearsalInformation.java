package com.gabea.mbaapi.model.entities;

import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.util.Date;

@Entity
@DynamicUpdate
@Table(name = "joined _rehearsal_information")
@Subselect("SELECT  u.id as user_id, u.instrument, u.name, p.id as presence_id, p.type, r.date, r.id as rehearsal_id" +
        " FROM user_auth u " +
        "inner join presence p on u.id = p.user_auth_id " +
        "inner join rehearsal r on r.id = p.rehearsal_id;")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RehearsalInformation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int userId;
    private InstrumentEnum instrument;
    private String name;
    private int presenceId;
    private PresenceType type;

    @DateTimeFormat(pattern="yyyy-MM-dd'T'HH:mm:ss.SSS")
    private Date date;
    private int rehearsalId;

}
