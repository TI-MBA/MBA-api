package com.gabea.mbaapi.model.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.*;

@Data
@Entity
@Table(name = "user_auth", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"email"})
})
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @NotNull
    private String email;
    @NotNull
    private String password;
    @NotNull
    private Integer adminLevel;

    @Column(name = "name")
    @NotNull
    private String name;

    @Column(name = "instrument")
    @NotNull
    private InstrumentEnum instrument;

    @Column(name = "situation")
    @NotNull
    private SituationEnum situation;

    @Column(name = "is_active")
    @NotNull
    private boolean isActive;

    @Column(name = "is_associated")
    @NotNull
    private boolean isAssociated;

    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    @OneToMany(mappedBy = "user")
    @JsonIgnore
    private List<Payment> paymentList = new ArrayList<>();

    @OneToMany(mappedBy = "user")
    @JsonBackReference
    private List<Presence> presenceList = new ArrayList<>();

    @ManyToMany(fetch = FetchType.EAGER, cascade = { CascadeType.DETACH, CascadeType.MERGE, CascadeType.REFRESH, CascadeType.PERSIST })
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_auth_id", referencedColumnName = "id"),
            inverseJoinColumns = @JoinColumn(name = "role_id", referencedColumnName = "id"))
    @JsonIgnore
    private Set<Role> roles = new HashSet<>();


    public User(String email, String password, Collection<? extends GrantedAuthority> mapRolesToAuthorities) {
    }

    public User(int id, String email, String password, InstrumentEnum instrument, String name, SituationEnum situation, boolean isActive, boolean isAssociated, Instant createdAt, Instant updatedAt, List<Presence> presenceList) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.instrument = instrument;
        this.name = name;
        this.situation = situation;
        this.isActive = isActive;
        this.isAssociated = isAssociated;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.presenceList = presenceList;
    }

    public Set<Role> setRolesByAdmin() {
        switch (adminLevel) {
            case 0:
                this.roles.add(new Role("ROLE_USER"));
                break;
            case 1:
                this.roles.add(new Role("ROLE_ADMIN"));
                break;
            case 2:
                this.roles.add(new Role("ROLE_FINANCE"));
                break;
            case 3:
                this.roles.add(new Role("ROLE_ROLL_CALL"));
                break;
            case 4:
                this.roles.add(new Role("ROLE_MASTERY"));
                break;
            default:
                this.roles.add(new Role("UNDEFINED"));
                break;
        }
        return this.roles;
   }
}