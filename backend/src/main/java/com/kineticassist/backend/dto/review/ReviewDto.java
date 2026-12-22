package com.kineticassist.backend.dto.review;

import java.time.Instant;

public record ReviewDto(
        Long id,
        Integer rating,
        String comment,
        String tags,
        String customerName,
        Instant createdAt
) {
}
