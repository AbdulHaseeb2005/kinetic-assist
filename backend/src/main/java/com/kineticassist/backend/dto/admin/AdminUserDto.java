package com.kineticassist.backend.dto.admin;

import java.time.Instant;

public record AdminUserDto(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        boolean active,
        Instant createdAt,
        long vehicleCount,
        long requestCount,
        Double rating,
        Boolean online,
        String skills,
        Boolean verified
) {
}
