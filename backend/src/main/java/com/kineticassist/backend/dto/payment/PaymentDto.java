package com.kineticassist.backend.dto.payment;

import com.kineticassist.backend.enums.PaymentMethod;
import com.kineticassist.backend.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentDto(
        Long id,
        Long requestId,
        BigDecimal amount,
        PaymentMethod method,
        PaymentStatus status,
        Instant paidAt,
        Instant createdAt,
        String demoNotice
) {
}
