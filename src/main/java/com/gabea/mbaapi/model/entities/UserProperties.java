package com.gabea.mbaapi.model.entities;


import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.*;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import com.gabea.mbaapi.model.enums.UserTypeEnum;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Getter
@Setter
@Table(name = "users_properties")
public class UserProperties {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "user_auth_id", referencedColumnName = "id")
    private UserAuth userAuth;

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

    @OneToMany(mappedBy = "userProperties")
    @JsonBackReference
    private List<Payment> paymentList = new ArrayList<>();

    public UserProperties(Integer id, String name, String email, String password, InstrumentEnum instrument, UserTypeEnum userType,
                          SituationEnum situation, boolean isActive, boolean isAssociated, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.instrument = instrument;
        this.situation = situation;
        this.isActive = isActive;
        this.isAssociated = isAssociated;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void addPayment(Payment payment) {
        paymentList.add(payment);
    }

    public void removePayment(Payment payment) {
        paymentList.remove(payment);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", instrument=" + instrument +
                ", situation=" + situation +
                ", isActive=" + isActive +
                ", isAssociated=" + isAssociated +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
