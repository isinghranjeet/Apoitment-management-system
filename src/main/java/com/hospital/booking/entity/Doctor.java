package com.hospital.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "doctors", indexes = @Index(name = "idx_doctor_specialization", columnList = "specialization_id"))
@Getter
@Setter
@NoArgsConstructor
public class Doctor {
    @Id
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "specialization_id", nullable = false)
    private Specialization specialization;

    @Column(nullable = false, unique = true, length = 80)
    private String licenseNumber;

    @Column(length = 2000)
    private String bio;

    @Column(name = "years_experience")
    private Integer yearsExperience;

    @Column(nullable = false)
    private boolean active = true;

    public Doctor(User user, Specialization specialization, String licenseNumber, String bio) {
        this(user, specialization, licenseNumber, bio, null);
    }

    public Doctor(User user, Specialization specialization, String licenseNumber, String bio, Integer yearsExperience) {
        this.user = user;
        this.specialization = specialization;
        this.licenseNumber = licenseNumber;
        this.bio = bio;
        this.yearsExperience = yearsExperience;
        this.active = true;
    }
}
