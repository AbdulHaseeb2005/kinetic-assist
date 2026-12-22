package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.ProviderAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProviderAvailabilityRepository extends JpaRepository<ProviderAvailability, Long> {

    Optional<ProviderAvailability> findByUserId(Long userId);
}
