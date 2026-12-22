package com.kineticassist.backend.dto.vehicle;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VehicleRequest(
        @NotBlank @Size(max = 60) String make,
        @NotBlank @Size(max = 60) String model,
        @Min(1950) @Max(2100) Integer year,
        @NotBlank @Size(max = 30) String plateNumber,
        @Size(max = 40) String color,
        Boolean isDefault
) {
}
