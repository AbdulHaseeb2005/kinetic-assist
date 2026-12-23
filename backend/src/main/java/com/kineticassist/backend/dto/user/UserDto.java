package com.kineticassist.backend.dto.user;

import java.time.Instant;

public record UserDto(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        boolean active,
        boolean emailVerified,
        Instant createdAt
) {
}
