package com.mda.lesson.person_service.repository;

import com.mda.lesson.person_service.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface AddressRepository extends JpaRepository<Address, UUID> {
    @Modifying
    @Query("""
        update Address a
        set a.active = false where a.id = :id
    """)
    void softDelete(UUID id);
}
