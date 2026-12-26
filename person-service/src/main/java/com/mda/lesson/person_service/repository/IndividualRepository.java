package com.mda.lesson.person_service.repository;

import com.mda.lesson.person_service.entity.Individual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IndividualRepository extends JpaRepository<Individual, UUID> {

//    @Query("""
//        from Individual i where (:emails) is not null or i.user.email in :emails
//    """)
    @Query("""
        select i from Individual i
        join fetch i.user u
        join fetch u.address a
        join fetch a.country
        where i.user.email in :emails
    """)
    List<Individual> findAllByEmails(List<String> emails);

    @Query("""
        from Individual i where (:emails) is not null
    """)
    List<Individual> findAllByEmailsNotNull(List<String> emails);

    @Modifying
    @Query("""
        update Individual i 
        set i.active = false where i.id = :id
    """)
    void softDelete(UUID id);

    @Query("""
        from Individual i where i.user.email = :email
    """)
    Optional<Individual> existByEmail(String email);

    @Query("""
        select i from Individual i
        join fetch i.user u
        join fetch u.address a
        join fetch a.country
        where i.id = :id
    """)
    Optional<Individual> findById(UUID id);
}
