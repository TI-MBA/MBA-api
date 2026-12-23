package com.gabea.mbaapi.model.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.gabea.mbaapi.model.enums.PresenceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.*;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Presence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private PresenceType type;

    @ManyToOne()
    @JoinColumn(name = "rehearsal_id")
    private Rehearsal rehearsal;

    @ManyToOne()
    @JoinColumn(name = "user_auth_id")
    private User user;

    public Presence(PresenceType presenceType, Rehearsal rehearsal, User user) {
        this.type = presenceType;
        this.rehearsal = rehearsal;
        this.user = user;
    }

    public Presence(PresenceType type) {
        this.type = type;
    }
}
