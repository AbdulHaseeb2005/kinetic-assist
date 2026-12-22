package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.ServiceRequest;
import com.kineticassist.backend.enums.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<ServiceRequest> findByIdAndCustomerId(Long id, Long customerId);

    List<ServiceRequest> findByProviderIdOrderByCreatedAtDesc(Long providerId);

    Optional<ServiceRequest> findByIdAndProviderId(Long id, Long providerId);

    List<ServiceRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);

    List<ServiceRequest> findAllByOrderByCreatedAtDesc();

    long countByStatus(RequestStatus status);

    long countByProviderIdAndStatus(Long providerId, RequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ServiceRequest r where r.id = :id")
    Optional<ServiceRequest> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select r from ServiceRequest r
            where r.status = com.kineticassist.backend.enums.RequestStatus.PENDING
              and r.provider is null
              and r.serviceCategory.id in :categoryIds
            order by r.createdAt asc
            """)
    List<ServiceRequest> findAvailableForProvider(@Param("categoryIds") List<Long> categoryIds);

    @Query("""
            select r from ServiceRequest r
            where r.status = com.kineticassist.backend.enums.RequestStatus.PENDING
              and r.provider is null
            order by r.createdAt asc
            """)
    List<ServiceRequest> findUnassignedPending();

    long countByCustomerIdAndStatus(Long customerId, RequestStatus status);
}
