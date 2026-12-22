package com.kineticassist.backend.dto.service;

import java.util.List;

public record ProviderProfileDto(
        Long id,
        Long userId,
        String fullName,
        String email,
        String phone,
        String skills,
        String bio,
        Double rating,
        Integer totalJobs,
        boolean verified,
        boolean online,
        Double latitude,
        Double longitude,
        long completedJobs,
        List<ProviderServiceDto> services
) {
}
