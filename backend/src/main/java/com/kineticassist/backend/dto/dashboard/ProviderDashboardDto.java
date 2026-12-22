package com.kineticassist.backend.dto.dashboard;

import com.kineticassist.backend.dto.request.ServiceRequestDto;

import java.math.BigDecimal;
import java.util.List;

public record ProviderDashboardDto(
        boolean online,
        long newRequests,
        long dispatchedRequests,
        long completedRequests,
        double completionRatePercent,
        BigDecimal earnings,
        long pendingPayments,
        List<ServiceRequestDto> availableRequests,
        List<ServiceRequestDto> recentRequests
) {
}
