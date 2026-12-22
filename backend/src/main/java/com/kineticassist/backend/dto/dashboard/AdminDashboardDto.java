package com.kineticassist.backend.dto.dashboard;

import com.kineticassist.backend.dto.request.ServiceRequestDto;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboardDto(
        long totalCustomers,
        long totalProviders,
        long activeProviders,
        long totalRequests,
        long pendingRequests,
        long inProgressRequests,
        long completedRequests,
        long cancelledRequests,
        BigDecimal paidRevenue,
        List<ServiceRequestDto> recentRequests
) {
}
