package com.mda.lesson.person_service.repository;

import com.mda.lesson.person_service.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CountryRepository extends JpaRepository<Country, Integer> {
    Optional<Country> findByCode(String countryCode);
}
