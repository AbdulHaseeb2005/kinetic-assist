package com.kineticassist.backend.dto.request;

import com.kineticassist.backend.enums.PaymentMethod;
import com.kineticassist.backend.enums.ProblemType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateServiceRequestDto(
        @NotNull Long vehicleId,
        @NotNull Long serviceCategoryId,
        @NotNull ProblemType problemType,
        PaymentMethod paymentMethod,
        @NotBlank @Size(max = 1000) String description,
        @Size(max = 200) String landmark,
        @Size(max = 300) String address,
        @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0") Double latitude,
        @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0") Double longitude,
        String imageBase64
) {
}
