package com.kineticassist.backend.dto.vehicle;

public record VehicleDto(
        Long id,
        String make,
        String model,
        Integer year,
        String plateNumber,
        String color,
        boolean isDefault
) {
}
