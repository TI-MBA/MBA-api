package com.gabea.mbaapi.model.entities;


import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.gabea.mbaapi.model.converter.SqlDateConverter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "observation")
    private String observation;
    @Column(name = "payment_value")
    private double paymentValue;
    @Column(columnDefinition="DATE default CURRENT_DATE")
    @Convert(converter = SqlDateConverter.class)
    private Date paymentDate;
    @Column(name = "date")
    private String date;
    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    @ManyToOne()
    @JoinColumn(name = "user_auth_id")
    @JsonBackReference
    private User user;
}
