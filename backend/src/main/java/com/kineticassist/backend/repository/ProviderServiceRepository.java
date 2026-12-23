package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.ProviderService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProviderServiceRepository extends JpaRepository<ProviderService, Long> {

    List<ProviderService> findByProviderId(Long providerId);

    Optional<ProviderService> findByProviderIdAndServiceCategoryId(Long providerId, Long serviceCategoryId);

    boolean existsByProviderIdAndServiceCategoryIdAndActiveTrue(Long providerId, Long serviceCategoryId);

    List<ProviderService> findByProviderIdAndActiveTrue(Long providerId);

    @Query("select ps.serviceCategory.id from ProviderService ps where ps.provider.id = :providerId and ps.active = true")
    List<Long> findActiveCategoryIdsByProviderId(@Param("providerId") Long providerId);

    @Query("select min(coalesce(ps.customPrice, ps.serviceCategory.basePrice)) from ProviderService ps "
            + "where ps.active = true and ps.provider.active = true and ps.serviceCategory.id = :categoryId")
    Optional<BigDecimal> findMinEffectivePrice(@Param("categoryId") Long categoryId);

    @Query("select ps.serviceCategory.id as categoryId, "
            + "min(coalesce(ps.customPrice, ps.serviceCategory.basePrice)) as price "
            + "from ProviderService ps where ps.active = true and ps.provider.active = true "
            + "group by ps.serviceCategory.id")
    List<CategoryPrice> findMinEffectivePrices();

    interface CategoryPrice {
        Long getCategoryId();

        BigDecimal getPrice();
    }
}
