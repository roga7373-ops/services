package com.mda.lesson.person_service.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@MappedSuperclass
public class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    @ColumnDefault("true")
    private Boolean active;

    @Column(nullable = false)
    @ColumnDefault("(now) at time zone 'utc'::text")
    private Instant created;

    @Column(nullable = false)
    @ColumnDefault("(now) at time zone 'utc'::text")
    private Instant updated;
}
