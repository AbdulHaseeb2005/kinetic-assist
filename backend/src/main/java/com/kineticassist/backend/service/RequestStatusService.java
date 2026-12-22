package com.kineticassist.backend.service;

import com.kineticassist.backend.entity.ProviderProfile;
import com.kineticassist.backend.entity.RequestStatusHistory;
import com.kineticassist.backend.entity.ServiceRequest;
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.exception.BadRequestException;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.repository.ProviderProfileRepository;
import com.kineticassist.backend.repository.RequestStatusHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * The single place where request status transitions are validated.
 * Every accepted transition is recorded in request_status_history.
 */
@Service
public class RequestStatusService {

    private static final Logger log = LoggerFactory.getLogger(RequestStatusService.class);

    private final RequestStatusHistoryRepository historyRepository;
    private final PaymentService paymentService;
    private final ProviderProfileRepository providerProfileRepository;

    public RequestStatusService(RequestStatusHistoryRepository historyRepository,
                                PaymentService paymentService,
                                ProviderProfileRepository providerProfileRepository) {
        this.historyRepository = historyRepository;
        this.paymentService = paymentService;
        this.providerProfileRepository = providerProfileRepository;
    }

    @Transactional
    public void applyTransition(ServiceRequest request, RequestStatus target, User actor, String note) {
        RequestStatus current = request.getStatus();
        if (current == target) {
            throw new ConflictException("Request is already " + target.name());
        }
        if (!current.allowedNextStatuses().contains(target)) {
            throw new ConflictException("Cannot change status from " + current.name() + " to " + target.name());
        }
        if (target == RequestStatus.ACCEPTED && request.getProvider() == null) {
            throw new BadRequestException("A provider must be assigned before accepting a request");
        }

        request.setStatus(target);
        switch (target) {
            case ACCEPTED -> request.setAcceptedAt(Instant.now());
            case COMPLETED -> {
                request.setCompletedAt(Instant.now());
                if (request.getFinalPrice() == null) {
                    request.setFinalPrice(request.getEstimatedPrice());
                }
                paymentService.createForCompletedRequest(request);
                updateProviderStats(request);
            }
            case CANCELLED -> {
                request.setCancelledAt(Instant.now());
                paymentService.cancelForRequest(request);
            }
            case REJECTED -> paymentService.cancelForRequest(request);
            default -> {
            }
        }

        historyRepository.save(new RequestStatusHistory(request, target, actor, note));
        log.info("Request {} moved {} -> {} by {}", request.getId(), current, target,
                actor == null ? "system" : actor.getEmail());
    }

    private void updateProviderStats(ServiceRequest request) {
        if (request.getProvider() == null) {
            return;
        }
        ProviderProfile profile = providerProfileRepository.findByUserId(request.getProvider().getId())
                .orElse(null);
        if (profile == null) {
            return;
        }
        profile.setTotalJobs(profile.getTotalJobs() + 1);
        providerProfileRepository.save(profile);
    }
}
