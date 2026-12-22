package com.kineticassist.backend.dto.dashboard;

import com.kineticassist.backend.dto.request.ServiceRequestDto;

import java.util.List;

public record CustomerDashboardDto(
        long totalRequests,
        long completedRequests,
        ServiceRequestDto activeRequest,
        List<ServiceRequestDto> recentRequests
) {
}
