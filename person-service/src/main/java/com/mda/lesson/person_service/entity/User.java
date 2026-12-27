package com.mda.lesson.person_service.entity;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@Getter
@Setter
@Entity
@Table(name = "users", schema = "person")
public class User extends BaseEntity {

    @Size(max = 128)
    @Column(name = "email", length = 128, nullable = false, unique = true)
    private String email;

    @Size(max = 128)
    @Column(name = "first_name", length = 128, nullable = false)
    private String firstName;

    @Size(max = 128)
    @Column(name = "last_name", length = 128, nullable = false)
    private String lastName;

    @Min(0)
    @Max(150)
    @Column(name = "age")
    private Integer age;

    @OneToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE})
    @JoinColumn(name = "address_id", nullable = false)
    private Address address;
}
