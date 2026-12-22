package com.kineticassist.backend.dto.request;

import com.kineticassist.backend.enums.RequestStatus;

import java.time.Instant;

public record StatusHistoryDto(
        RequestStatus status,
        String note,
        String changedBy,
        Instant createdAt
) {
}
