package com.kineticassist.backend.dto.service;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ProviderServiceUpdateRequest(
        @NotNull Boolean active,
        @DecimalMin(value = "0.0") @Digits(integer = 10, fraction = 2) BigDecimal customPrice
) {
}
