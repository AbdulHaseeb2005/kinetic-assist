package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.ProviderService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProviderServiceRepository extends JpaRepository<ProviderService, Long> {

    List<ProviderService> findByProviderId(Long providerId);

    Optional<ProviderService> findByProviderIdAndServiceCategoryId(Long providerId, Long serviceCategoryId);

    boolean existsByProviderIdAndServiceCategoryIdAndActiveTrue(Long providerId, Long serviceCategoryId);

    List<ProviderService> findByProviderIdAndActiveTrue(Long providerId);

    @Query("select ps.serviceCategory.id from ProviderService ps where ps.provider.id = :providerId and ps.active = true")
    List<Long> findActiveCategoryIdsByProviderId(@Param("providerId") Long providerId);
}
