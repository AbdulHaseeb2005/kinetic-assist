package com.kineticassist.backend.service;

import com.kineticassist.backend.entity.Payment;
import com.kineticassist.backend.entity.ServiceRequest;
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.PaymentStatus;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payment lifecycle rules:
 * completion -> PENDING payment; cash/demo confirmation -> PAID.
 * No real payment gateway is connected.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    /** Creates the pending payment when a request is completed. Never marks it paid automatically. */
    @Transactional
    public Payment createForCompletedRequest(ServiceRequest request) {
        return paymentRepository.findByRequestId(request.getId()).orElseGet(() -> {
            BigDecimal amount = request.getFinalPrice() != null
                    ? request.getFinalPrice()
                    : request.getEstimatedPrice();
            Payment payment = new Payment(request, amount, request.getPaymentMethod());
            return paymentRepository.save(payment);
        });
    }

    @Transactional
    public Payment markPaid(Payment payment) {
        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            throw new ConflictException("This payment was cancelled and cannot be paid");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            return payment;
        }
        if (payment.getRequest().getStatus() != RequestStatus.COMPLETED) {
            throw new ConflictException("Payment can only be confirmed after the service is completed");
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());
        return paymentRepository.save(payment);
    }

    @Transactional
    public void cancelForRequest(ServiceRequest request) {
        paymentRepository.findByRequestId(request.getId()).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.CANCELLED);
                paymentRepository.save(payment);
            }
        });
    }

    @Transactional
    public Payment markCancelled(Payment payment) {
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new ConflictException("A paid payment cannot be cancelled");
        }
        payment.setStatus(PaymentStatus.CANCELLED);
        return paymentRepository.save(payment);
    }
}
