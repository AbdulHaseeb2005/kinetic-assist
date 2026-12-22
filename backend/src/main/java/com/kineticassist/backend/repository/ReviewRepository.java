package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByRequestId(Long requestId);

    boolean existsByRequestId(Long requestId);

    List<Review> findByProviderIdOrderByCreatedAtDesc(Long providerId);

    long countByProviderId(Long providerId);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.provider.id = :providerId")
    Double averageRatingForProvider(@Param("providerId") Long providerId);
}
