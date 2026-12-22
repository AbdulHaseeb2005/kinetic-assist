package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.Payment;
import com.kineticassist.backend.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByRequestId(Long requestId);

    List<Payment> findAllByOrderByCreatedAtDesc();

    @Query("""
            select p from Payment p
            where p.request.provider.id = :providerId
              and p.request.status = com.kineticassist.backend.enums.RequestStatus.COMPLETED
              and p.status = com.kineticassist.backend.enums.PaymentStatus.PAID
            order by p.paidAt desc
            """)
    List<Payment> findEarnedByProvider(@Param("providerId") Long providerId);

    @Query("""
            select p from Payment p
            where p.request.provider.id = :providerId
              and p.request.status = com.kineticassist.backend.enums.RequestStatus.COMPLETED
              and p.status = com.kineticassist.backend.enums.PaymentStatus.PENDING
            order by p.createdAt desc
            """)
    List<Payment> findPendingForProvider(@Param("providerId") Long providerId);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.request.provider.id = :providerId
              and p.request.status = com.kineticassist.backend.enums.RequestStatus.COMPLETED
              and p.status = com.kineticassist.backend.enums.PaymentStatus.PAID
            """)
    BigDecimal sumEarnedByProvider(@Param("providerId") Long providerId);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.request.provider.id = :providerId
              and p.request.status = com.kineticassist.backend.enums.RequestStatus.COMPLETED
              and p.status = com.kineticassist.backend.enums.PaymentStatus.PAID
              and p.paidAt >= :start
            """)
    BigDecimal sumEarnedByProviderSince(@Param("providerId") Long providerId, @Param("start") Instant start);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.status = com.kineticassist.backend.enums.PaymentStatus.PAID
            """)
    BigDecimal sumAllPaid();

    long countByStatus(PaymentStatus status);
}
