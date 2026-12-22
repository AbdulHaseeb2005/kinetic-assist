package com.kineticassist.backend.dto.service;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceCategoryRequest(
        @NotBlank @Size(max = 80) String name,
        @Size(max = 500) String description,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 10, fraction = 2) BigDecimal basePrice,
        @NotNull @Min(5) @Max(240) Integer etaMinutes,
        @Size(max = 40) String iconKey,
        Boolean active
) {
}
