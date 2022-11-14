package com.gabea.mbaapi.model.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Presence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private PresenceType type;

    @ManyToOne
    @JoinColumn(name = "rehearsal_id")
    @JsonBackReference
    private Rehearsal rehearsal;

    @ManyToOne
    @JoinColumn(name = "user_auth_id")
    @JsonBackReference
    private User user;
}
