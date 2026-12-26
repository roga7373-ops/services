package com.mda.lesson.person_service.repository;

import com.mda.lesson.person_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    @Modifying
    @Query("""
        update User u
        set u.active = false where u.id = :id
    """)
    void softDelete(UUID id);
}
