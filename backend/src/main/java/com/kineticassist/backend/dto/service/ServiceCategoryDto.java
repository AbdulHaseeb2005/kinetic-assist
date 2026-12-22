package com.kineticassist.backend.dto.service;

import java.math.BigDecimal;

public record ServiceCategoryDto(
        Long id,
        String name,
        String description,
        BigDecimal basePrice,
        Integer etaMinutes,
        String iconKey,
        boolean active
) {
}
