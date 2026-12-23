package com.kineticassist.backend.service;

import com.kineticassist.backend.dto.dashboard.EarningsDto;
import com.kineticassist.backend.dto.dashboard.ProviderDashboardDto;
import com.kineticassist.backend.dto.payment.PaymentDto;
import com.kineticassist.backend.dto.request.AvailabilityRequest;
import com.kineticassist.backend.dto.request.ServiceRequestDto;
import com.kineticassist.backend.dto.request.UpdateStatusRequest;
import com.kineticassist.backend.dto.service.ProviderProfileDto;
import com.kineticassist.backend.dto.service.ProviderProfileUpdateRequest;
import com.kineticassist.backend.dto.service.ProviderServiceDto;
import com.kineticassist.backend.dto.service.ProviderServiceUpdateRequest;
import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.PaymentMethod;
import com.kineticassist.backend.enums.PaymentStatus;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.exception.BadRequestException;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.exception.ForbiddenException;
import com.kineticassist.backend.exception.NotFoundException;
import com.kineticassist.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class ProviderOperationsService {

    private final ServiceRequestRepository requestRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final PaymentRepository paymentRepository;
    private final RequestStatusService requestStatusService;
    private final PaymentService paymentService;
    private final AuthService authService;
    private final DtoMapper mapper;

    public ProviderOperationsService(ServiceRequestRepository requestRepository,
                                     ServiceCategoryRepository categoryRepository,
                                     ProviderServiceRepository providerServiceRepository,
                                     ProviderProfileRepository providerProfileRepository,
                                     ProviderAvailabilityRepository availabilityRepository,
                                     PaymentRepository paymentRepository,
                                     RequestStatusService requestStatusService,
                                     PaymentService paymentService,
                                     AuthService authService,
                                     DtoMapper mapper) {
        this.requestRepository = requestRepository;
        this.categoryRepository = categoryRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.paymentRepository = paymentRepository;
        this.requestStatusService = requestStatusService;
        this.paymentService = paymentService;
        this.authService = authService;
        this.mapper = mapper;
    }

    // ----- profile / availability -----

    @Transactional
    public ProviderProfileDto getProfile(User provider) {
        ProviderProfile profile = ensureProfile(provider);
        ProviderAvailability availability = ensureAvailability(provider);
        List<ProviderService> services = ensureServiceLinks(provider);
        long completed = requestRepository.countByProviderIdAndStatus(provider.getId(), RequestStatus.COMPLETED);
        return mapper.toProviderProfileDto(provider, profile, availability, services, completed);
    }

    @Transactional
    public ProviderProfileDto updateProfile(User provider, ProviderProfileUpdateRequest request) {
        ProviderProfile profile = ensureProfile(provider);
        provider.setFullName(request.fullName().trim());
        if (request.phone() != null) {
            provider.setPhone(request.phone().trim());
        }
        profile.setSkills(request.skills());
        profile.setBio(request.bio());
        providerProfileRepository.save(profile);
        authService.applyCredentials(provider, request.email(), request.password(), request.currentPassword());
        return getProfile(provider);
    }

    @Transactional
    public ProviderProfileDto setAvailability(User provider, AvailabilityRequest request) {
        ProviderAvailability availability = ensureAvailability(provider);
        if (request.online() != null) {
            availability.setOnline(request.online());
        }
        if (request.latitude() != null) {
            availability.setLatitude(request.latitude());
        }
        if (request.longitude() != null) {
            availability.setLongitude(request.longitude());
        }
        availability.setUpdatedAt(Instant.now());
        availabilityRepository.save(availability);
        return getProfile(provider);
    }

    // ----- offered services (provider_services) -----

    @Transactional
    public List<ProviderServiceDto> listServices(User provider) {
        return ensureServiceLinks(provider).stream().map(mapper::toProviderServiceDto).toList();
    }

    @Transactional
    public ProviderServiceDto updateService(User provider, Long categoryId, ProviderServiceUpdateRequest request) {
        ServiceCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Service category not found"));
        ProviderService link = providerServiceRepository
                .findByProviderIdAndServiceCategoryId(provider.getId(), categoryId)
                .orElseGet(() -> new ProviderService(provider, category));
        link.setActive(request.active());
        link.setCustomPrice(request.customPrice());
        providerServiceRepository.save(link);
        return mapper.toProviderServiceDto(link);
    }

    // ----- requests -----

    @Transactional(readOnly = true)
    public List<ServiceRequestDto> availableRequests(User provider) {
        ProviderAvailability availability = availabilityRepository.findByUserId(provider.getId()).orElse(null);
        if (availability == null || !availability.isOnline()) {
            return List.of();
        }
        List<Long> categoryIds = providerServiceRepository.findActiveCategoryIdsByProviderId(provider.getId());
        if (categoryIds.isEmpty()) {
            return List.of();
        }
        return requestRepository.findAvailableForProvider(categoryIds)
                .stream().map(mapper::toRequestDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestDto> assignedRequests(User provider, RequestStatus status) {
        return requestRepository.findByProviderIdOrderByCreatedAtDesc(provider.getId())
                .stream()
                .filter(r -> status == null || r.getStatus() == status)
                .map(mapper::toRequestDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceRequestDto getRequest(User provider, Long requestId) {
        ServiceRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));
        boolean assignedToMe = request.getProvider() != null && request.getProvider().getId().equals(provider.getId());
        boolean offersCategory = request.getServiceCategory() != null
                && providerServiceRepository.existsByProviderIdAndServiceCategoryIdAndActiveTrue(
                        provider.getId(), request.getServiceCategory().getId());
        boolean availableToMe = request.getProvider() == null
                && request.getStatus() == RequestStatus.PENDING
                && offersCategory;
        if (!assignedToMe && !availableToMe) {
            throw new ForbiddenException("This request is not assigned to you");
        }
        return mapper.toRequestDto(request);
    }

    @Transactional
    public ServiceRequestDto acceptRequest(User provider, Long requestId) {
        ServiceRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));

        if (request.getStatus() != RequestStatus.PENDING || request.getProvider() != null) {
            throw new ConflictException("This request has already been assigned to a provider");
        }
        ProviderAvailability availability = availabilityRepository.findByUserId(provider.getId()).orElse(null);
        if (availability == null || !availability.isOnline()) {
            throw new ConflictException("Go online before accepting requests");
        }
        if (!providerServiceRepository.existsByProviderIdAndServiceCategoryIdAndActiveTrue(
                provider.getId(), request.getServiceCategory().getId())) {
            throw new ForbiddenException("You do not offer this service category");
        }

        request.setProvider(provider);
        request.setEstimatedPrice(providerPrice(provider.getId(), request));
        requestStatusService.applyTransition(request, RequestStatus.ACCEPTED, provider, "Accepted by provider");
        return mapper.toRequestDto(requestRepository.save(request));
    }

    @Transactional
    public ServiceRequestDto rejectRequest(User provider, Long requestId) {
        ServiceRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));

        if (request.getProvider() != null && !request.getProvider().getId().equals(provider.getId())) {
            throw new ForbiddenException("This request is assigned to another provider");
        }
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("Only pending requests can be rejected");
        }
        if (request.getProvider() != null) {
            throw new ConflictException("You have already accepted this request");
        }

        requestStatusService.applyTransition(request, RequestStatus.REJECTED, provider,
                "Declined by provider " + provider.getFullName());
        return mapper.toRequestDto(requestRepository.save(request));
    }

    @Transactional
    public ServiceRequestDto updateStatus(User provider, Long requestId, UpdateStatusRequest update) {
        ServiceRequest request = requestRepository.findByIdAndProviderId(requestId, provider.getId())
                .orElseThrow(() -> new NotFoundException("Assigned request not found"));

        Set<RequestStatus> providerTargets = Set.of(
                RequestStatus.ON_THE_WAY, RequestStatus.ARRIVED, RequestStatus.COMPLETED);
        if (!providerTargets.contains(update.status())) {
            throw new BadRequestException("Providers can only set ON_THE_WAY, ARRIVED or COMPLETED");
        }
        if (update.status() == RequestStatus.COMPLETED && request.getStatus() != RequestStatus.ARRIVED) {
            throw new ConflictException("The provider must arrive before completing the service");
        }

        requestStatusService.applyTransition(request, update.status(), provider,
                update.note() == null ? "Status updated by provider" : update.note());
        return mapper.toRequestDto(requestRepository.save(request));
    }

    @Transactional
    public PaymentDto confirmCashPayment(User provider, Long requestId) {
        ServiceRequest request = requestRepository.findByIdAndProviderId(requestId, provider.getId())
                .orElseThrow(() -> new NotFoundException("Assigned request not found"));
        Payment payment = paymentRepository.findByRequestId(requestId)
                .orElseThrow(() -> new NotFoundException("No payment exists for this request"));
        if (payment.getMethod() != PaymentMethod.CASH) {
            throw new BadRequestException("This is an online demo payment; the customer confirms it");
        }
        return mapper.toPaymentDto(paymentService.markPaid(payment));
    }

    // ----- earnings / dashboard -----

    @Transactional(readOnly = true)
    public EarningsDto earnings(User provider) {
        List<Payment> paid = paymentRepository.findEarnedByProvider(provider.getId());
        List<Payment> pending = paymentRepository.findPendingForProvider(provider.getId());
        BigDecimal total = paymentRepository.sumEarnedByProvider(provider.getId());
        Instant monthStart = ZonedDateTime.now(ZoneOffset.UTC)
                .withDayOfMonth(1).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        BigDecimal thisMonth = paymentRepository.sumEarnedByProviderSince(provider.getId(), monthStart);
        BigDecimal pendingAmount = pending.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new EarningsDto(total, thisMonth, pendingAmount, paid.size(),
                paid.stream().map(mapper::toPaymentDto).toList(),
                pending.stream().map(mapper::toPaymentDto).toList());
    }

    @Transactional(readOnly = true)
    public ProviderDashboardDto dashboard(User provider) {
        ProviderAvailability availability = availabilityRepository.findByUserId(provider.getId()).orElse(null);
        List<ServiceRequestDto> available = availableRequests(provider);
        List<ServiceRequest> assigned = requestRepository.findByProviderIdOrderByCreatedAtDesc(provider.getId());
        long dispatched = assigned.stream()
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED
                        || r.getStatus() == RequestStatus.ON_THE_WAY
                        || r.getStatus() == RequestStatus.ARRIVED)
                .count();
        long completed = assigned.stream().filter(r -> r.getStatus() == RequestStatus.COMPLETED).count();
        double rate = assigned.isEmpty() ? 0.0 : (completed * 100.0) / assigned.size();
        BigDecimal earned = paymentRepository.sumEarnedByProvider(provider.getId());
        long pendingPayments = paymentRepository.findPendingForProvider(provider.getId()).size();

        List<ServiceRequestDto> recent = assigned.stream()
                .sorted(Comparator.comparing(ServiceRequest::getCreatedAt).reversed())
                .limit(5)
                .map(mapper::toRequestDto)
                .toList();

        return new ProviderDashboardDto(
                availability != null && availability.isOnline(),
                available.size(),
                dispatched,
                completed,
                Math.round(rate * 10.0) / 10.0,
                earned,
                pendingPayments,
                available.stream().limit(5).toList(),
                recent);
    }

    // ----- helpers -----

    private ProviderProfile ensureProfile(User provider) {
        return providerProfileRepository.findByUserId(provider.getId()).orElseGet(() -> {
            ProviderProfile profile = new ProviderProfile(provider, "Roadside assistance", null);
            return providerProfileRepository.save(profile);
        });
    }

    private ProviderAvailability ensureAvailability(User provider) {
        return availabilityRepository.findByUserId(provider.getId()).orElseGet(() -> {
            ProviderAvailability availability = new ProviderAvailability(provider);
            return availabilityRepository.save(availability);
        });
    }

    private List<ProviderService> ensureServiceLinks(User provider) {
        List<ProviderService> links = providerServiceRepository.findByProviderId(provider.getId());
        boolean hadLinks = !links.isEmpty();
        Set<Long> linkedCategoryIds = links.stream()
                .map(link -> link.getServiceCategory().getId())
                .collect(java.util.stream.Collectors.toSet());
        List<ServiceCategory> categories = categoryRepository.findByActiveTrueOrderByNameAsc();
        List<ProviderService> created = categories.stream()
                .filter(category -> !linkedCategoryIds.contains(category.getId()))
                .map(category -> new ProviderService(provider, category))
                .toList();
        if (!created.isEmpty()) {
            if (hadLinks) {
                created.forEach(link -> link.setActive(false));
            }
            providerServiceRepository.saveAll(created);
            links = new java.util.ArrayList<>(links);
            links.addAll(created);
        }
        return links.stream()
                .sorted(Comparator.comparing(ps -> ps.getServiceCategory().getName()))
                .toList();
    }

    private BigDecimal providerPrice(Long providerId, ServiceRequest request) {
        return providerServiceRepository
                .findByProviderIdAndServiceCategoryId(providerId, request.getServiceCategory().getId())
                .map(ProviderService::getCustomPrice)
                .filter(price -> price != null)
                .orElse(request.getServiceCategory().getBasePrice());
    }
}
