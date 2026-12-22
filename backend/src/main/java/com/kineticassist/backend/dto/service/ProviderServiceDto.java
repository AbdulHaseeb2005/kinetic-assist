package com.kineticassist.backend.dto.service;

import java.math.BigDecimal;

public record ProviderServiceDto(
        Long categoryId,
        String name,
        String description,
        BigDecimal basePrice,
        BigDecimal customPrice,
        Integer etaMinutes,
        String iconKey,
        boolean active
) {
}
