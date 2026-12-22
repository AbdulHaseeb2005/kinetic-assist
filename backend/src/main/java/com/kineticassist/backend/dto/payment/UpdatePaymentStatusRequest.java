package com.kineticassist.backend.dto.payment;

public record UpdatePaymentStatusRequest(
        com.kineticassist.backend.enums.PaymentStatus status
) {
}
