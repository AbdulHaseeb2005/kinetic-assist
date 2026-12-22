package com.kineticassist.backend.dto.request;

public record ContactDto(
        Long id,
        String fullName,
        String phone,
        Double rating,
        Integer totalJobs,
        String vehicleName,
        String plateNumber
) {
}
