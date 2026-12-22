package com.kineticassist.backend.dto.request;

import com.kineticassist.backend.dto.payment.PaymentDto;
import com.kineticassist.backend.dto.review.ReviewDto;
import com.kineticassist.backend.dto.service.ServiceCategoryDto;
import com.kineticassist.backend.dto.vehicle.VehicleDto;
import com.kineticassist.backend.enums.PaymentMethod;
import com.kineticassist.backend.enums.ProblemType;
import com.kineticassist.backend.enums.RequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ServiceRequestDto(
        Long id,
        RequestStatus status,
        ProblemType problemType,
        PaymentMethod paymentMethod,
        String description,
        String landmark,
        String address,
        Double latitude,
        Double longitude,
        String imageBase64,
        BigDecimal estimatedPrice,
        BigDecimal finalPrice,
        Instant createdAt,
        Instant acceptedAt,
        Instant completedAt,
        Instant cancelledAt,
        ContactDto customer,
        ContactDto provider,
        VehicleDto vehicle,
        ServiceCategoryDto serviceCategory,
        List<StatusHistoryDto> statusHistory,
        ReviewDto review,
        PaymentDto payment
) {
}
