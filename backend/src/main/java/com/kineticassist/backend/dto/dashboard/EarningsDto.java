package com.kineticassist.backend.dto.dashboard;

import com.kineticassist.backend.dto.payment.PaymentDto;

import java.math.BigDecimal;
import java.util.List;

public record EarningsDto(
        BigDecimal totalEarned,
        BigDecimal thisMonthEarned,
        BigDecimal pendingAmount,
        long completedCount,
        List<PaymentDto> paidPayments,
        List<PaymentDto> pendingPayments
) {
}
