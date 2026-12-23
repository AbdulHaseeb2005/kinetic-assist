package com.kineticassist.backend.service;

import com.kineticassist.backend.dto.admin.AdminUserDto;
import com.kineticassist.backend.dto.admin.AssignProviderRequest;
import com.kineticassist.backend.dto.admin.CreateProviderRequest;
import com.kineticassist.backend.dto.admin.UserStatusRequest;
import com.kineticassist.backend.dto.dashboard.AdminDashboardDto;
import com.kineticassist.backend.dto.payment.PaymentDto;
import com.kineticassist.backend.dto.payment.UpdatePaymentStatusRequest;
import com.kineticassist.backend.dto.request.ServiceRequestDto;
import com.kineticassist.backend.dto.request.UpdateStatusRequest;
import com.kineticassist.backend.dto.service.ProviderProfileDto;
import com.kineticassist.backend.dto.service.ProviderServiceDto;
import com.kineticassist.backend.dto.service.ProviderServiceUpdateRequest;
import com.kineticassist.backend.dto.service.ServiceCategoryDto;
import com.kineticassist.backend.dto.service.ServiceCategoryRequest;
import com.kineticassist.backend.dto.user.UpdateProfileRequest;
import com.kineticassist.backend.dto.user.UserDto;
import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.PaymentStatus;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.enums.Role;
import com.kineticassist.backend.exception.BadRequestException;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.exception.ForbiddenException;
import com.kineticassist.backend.exception.NotFoundException;
import com.kineticassist.backend.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ServiceRequestRepository requestRepository;
    private final RequestStatusHistoryRepository historyRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final PaymentRepository paymentRepository;
    private final RequestStatusService requestStatusService;
    private final PaymentService paymentService;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper mapper;

    public AdminService(UserRepository userRepository,
                        VehicleRepository vehicleRepository,
                        ServiceCategoryRepository categoryRepository,
                        ServiceRequestRepository requestRepository,
                        RequestStatusHistoryRepository historyRepository,
                        ProviderProfileRepository providerProfileRepository,
                        ProviderAvailabilityRepository availabilityRepository,
                        ProviderServiceRepository providerServiceRepository,
                        PaymentRepository paymentRepository,
                        RequestStatusService requestStatusService,
                        PaymentService paymentService,
                        AuthService authService,
                        PasswordEncoder passwordEncoder,
                        DtoMapper mapper) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.categoryRepository = categoryRepository;
        this.requestRepository = requestRepository;
        this.historyRepository = historyRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.paymentRepository = paymentRepository;
        this.requestStatusService = requestStatusService;
        this.paymentService = paymentService;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
    }

    // ----- dashboard -----

    @Transactional(readOnly = true)
    public AdminDashboardDto dashboard() {
        long totalRequests = requestRepository.count();
        long pending = requestRepository.countByStatus(RequestStatus.PENDING);
        long inProgress = requestRepository.countByStatus(RequestStatus.ACCEPTED)
                + requestRepository.countByStatus(RequestStatus.ON_THE_WAY)
                + requestRepository.countByStatus(RequestStatus.ARRIVED);
        long completed = requestRepository.countByStatus(RequestStatus.COMPLETED);
        long cancelled = requestRepository.countByStatus(RequestStatus.CANCELLED)
                + requestRepository.countByStatus(RequestStatus.REJECTED);

        return new AdminDashboardDto(
                userRepository.countByRole(Role.CUSTOMER),
                userRepository.countByRole(Role.PROVIDER),
                userRepository.countByRoleAndActiveTrue(Role.PROVIDER),
                totalRequests,
                pending,
                inProgress,
                completed,
                cancelled,
                paymentRepository.sumAllPaid(),
                requestRepository.findAllByOrderByCreatedAtDesc()
                        .stream().limit(6).map(mapper::toRequestDto).toList());
    }

    // ----- users -----

    @Transactional(readOnly = true)
    public List<AdminUserDto> listUsers(Role role, Boolean active, String query) {
        String needle = query == null ? "" : query.trim().toLowerCase();
        return userRepository.findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> active == null || u.isActive() == active)
                .filter(u -> needle.isEmpty()
                        || u.getFullName().toLowerCase().contains(needle)
                        || u.getEmail().toLowerCase().contains(needle)
                        || (u.getPhone() != null && u.getPhone().contains(needle)))
                .sorted(Comparator.comparing(User::getCreatedAt).reversed())
                .map(this::toAdminUserDto)
                .toList();
    }

    @Transactional
    public AdminUserDto setUserStatus(User admin, Long userId, UserStatusRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getId().equals(admin.getId()) && !request.active()) {
            throw new BadRequestException("You cannot suspend your own admin account");
        }
        user.setActive(request.active());
        userRepository.save(user);
        return toAdminUserDto(user);
    }

    @Transactional
    public AdminUserDto createProvider(CreateProviderRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User provider = new User(request.fullName().trim(), email, request.phone().trim(),
                passwordEncoder.encode(request.password()), Role.PROVIDER);
        userRepository.save(provider);

        String skills = request.skills() == null || request.skills().isBlank() ? null : request.skills().trim();
        String bio = request.bio() == null || request.bio().isBlank() ? null : request.bio().trim();
        ProviderProfile profile = new ProviderProfile(provider, skills, bio);
        profile.setVerified(true);
        providerProfileRepository.save(profile);

        ProviderAvailability availability = new ProviderAvailability(provider);
        availabilityRepository.save(availability);

        for (ServiceCategory category : categoryRepository.findByActiveTrueOrderByNameAsc()) {
            providerServiceRepository.save(new ProviderService(provider, category));
        }
        return toAdminUserDto(provider);
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> listProviders(Boolean onlineOnly) {
        return userRepository.findByRole(Role.PROVIDER).stream()
                .filter(User::isActive)
                .filter(u -> {
                    if (onlineOnly == null || !onlineOnly) {
                        return true;
                    }
                    return availabilityRepository.findByUserId(u.getId())
                            .map(ProviderAvailability::isOnline)
                            .orElse(false);
                })
                .map(this::toAdminUserDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProviderProfileDto> providerProfiles() {
        return userRepository.findByRole(Role.PROVIDER).stream()
                .map(provider -> {
                    ProviderProfile profile = providerProfileRepository.findByUserId(provider.getId()).orElse(null);
                    ProviderAvailability availability = availabilityRepository.findByUserId(provider.getId()).orElse(null);
                    List<ProviderService> services = ensureServiceLinks(provider);
                    long completed = requestRepository.countByProviderIdAndStatus(provider.getId(), RequestStatus.COMPLETED);
                    return mapper.toProviderProfileDto(provider, profile, availability, services, completed);
                })
                .toList();
    }

    @Transactional
    public AdminUserDto verifyProvider(Long providerId) {
        User provider = userRepository.findById(providerId)
                .orElseThrow(() -> new NotFoundException("Provider not found"));
        if (provider.getRole() != Role.PROVIDER) {
            throw new BadRequestException("The selected user is not a provider");
        }
        ProviderProfile profile = providerProfileRepository.findByUserId(providerId)
                .orElseGet(() -> providerProfileRepository.save(
                        new ProviderProfile(provider, "Roadside assistance", null)));
        profile.setVerified(true);
        providerProfileRepository.save(profile);
        provider.setActive(true);
        userRepository.save(provider);
        ensureServiceLinks(provider);
        return toAdminUserDto(provider);
    }

    @Transactional
    public ProviderServiceDto updateProviderService(Long providerId, Long categoryId,
                                                    ProviderServiceUpdateRequest request) {
        User provider = userRepository.findById(providerId)
                .orElseThrow(() -> new NotFoundException("Provider not found"));
        if (provider.getRole() != Role.PROVIDER) {
            throw new BadRequestException("The selected user is not a provider");
        }
        ServiceCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Service category not found"));
        ProviderService link = providerServiceRepository
                .findByProviderIdAndServiceCategoryId(providerId, categoryId)
                .orElseGet(() -> new ProviderService(provider, category));
        link.setActive(request.active());
        link.setCustomPrice(request.customPrice());
        return mapper.toProviderServiceDto(providerServiceRepository.save(link));
    }

    private List<ProviderService> ensureServiceLinks(User provider) {
        List<ProviderService> links = providerServiceRepository.findByProviderId(provider.getId());
        boolean hadLinks = !links.isEmpty();
        java.util.Set<Long> linkedCategoryIds = links.stream()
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

    // ----- categories -----

    @Transactional(readOnly = true)
    public List<ServiceCategoryDto> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(mapper::toCategoryDto).toList();
    }

    @Transactional
    public ServiceCategoryDto createCategory(ServiceCategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("A service category with this name already exists");
        }
        ServiceCategory category = new ServiceCategory(request.name().trim(), request.description(),
                request.basePrice(), request.etaMinutes(), request.iconKey());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        ServiceCategory saved = categoryRepository.save(category);
        for (User provider : userRepository.findByRole(Role.PROVIDER)) {
            ensureServiceLinks(provider);
        }
        return mapper.toCategoryDto(saved);
    }

    @Transactional
    public ServiceCategoryDto updateCategory(Long id, ServiceCategoryRequest request) {
        ServiceCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Service category not found"));
        if (!category.getName().equalsIgnoreCase(request.name().trim())
                && categoryRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("A service category with this name already exists");
        }
        category.setName(request.name().trim());
        category.setDescription(request.description());
        category.setBasePrice(request.basePrice());
        category.setEtaMinutes(request.etaMinutes());
        category.setIconKey(request.iconKey());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return mapper.toCategoryDto(categoryRepository.save(category));
    }

    /**
     * Keeps historical requests intact: deleting a category deactivates it instead of removing the row.
     */
    @Transactional
    public void deleteCategory(Long id) {
        ServiceCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Service category not found"));
        category.setActive(false);
        categoryRepository.save(category);
    }

    // ----- requests -----

    @Transactional(readOnly = true)
    public List<ServiceRequestDto> listRequests(RequestStatus status) {
        List<ServiceRequest> requests = requestRepository.findAllByOrderByCreatedAtDesc();
        return requests.stream()
                .filter(r -> status == null || r.getStatus() == status)
                .map(mapper::toRequestDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceRequestDto getRequest(Long id) {
        return requestRepository.findById(id)
                .map(mapper::toRequestDto)
                .orElseThrow(() -> new NotFoundException("Request not found"));
    }

    @Transactional
    public ServiceRequestDto assignProvider(User admin, Long requestId, AssignProviderRequest request) {
        ServiceRequest entity = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));
        if (entity.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("Only pending requests can be assigned");
        }
        if (entity.getProvider() != null) {
            throw new ConflictException("This request already has a provider");
        }
        User provider = userRepository.findById(request.providerId())
                .orElseThrow(() -> new NotFoundException("Provider not found"));
        if (provider.getRole() != Role.PROVIDER) {
            throw new BadRequestException("The selected user is not a provider");
        }
        if (!provider.isActive()) {
            throw new BadRequestException("The selected provider is suspended");
        }
        if (!providerServiceRepository.existsByProviderIdAndServiceCategoryIdAndActiveTrue(
                provider.getId(), entity.getServiceCategory().getId())) {
            throw new ConflictException("The selected provider does not offer this service category");
        }

        entity.setProvider(provider);
        entity.setEstimatedPrice(providerServiceRepository
                .findByProviderIdAndServiceCategoryId(provider.getId(), entity.getServiceCategory().getId())
                .map(ProviderService::getCustomPrice)
                .filter(price -> price != null)
                .orElse(entity.getServiceCategory().getBasePrice()));

        requestStatusService.applyTransition(entity, RequestStatus.ACCEPTED, admin,
                "Assigned by admin to " + provider.getFullName());
        return mapper.toRequestDto(requestRepository.save(entity));
    }

    @Transactional
    public ServiceRequestDto updateRequestStatus(User admin, Long requestId, UpdateStatusRequest request) {
        ServiceRequest entity = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));
        requestStatusService.applyTransition(entity, request.status(), admin,
                request.note() == null ? "Status updated by admin" : request.note());
        return mapper.toRequestDto(requestRepository.save(entity));
    }

    // ----- payments -----

    @Transactional(readOnly = true)
    public List<PaymentDto> listPayments() {
        return paymentRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(mapper::toPaymentDto).toList();
    }

    @Transactional
    public PaymentDto updatePaymentStatus(Long paymentId, UpdatePaymentStatusRequest request) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new NotFoundException("Payment not found"));
        if (request.status() == null) {
            throw new BadRequestException("Payment status is required");
        }
        if (request.status() == PaymentStatus.PAID) {
            return mapper.toPaymentDto(paymentService.markPaid(payment));
        }
        if (request.status() == PaymentStatus.CANCELLED) {
            return mapper.toPaymentDto(paymentService.markCancelled(payment));
        }
        throw new BadRequestException("Admin can only mark a payment PAID or CANCELLED");
    }

    // ----- profile -----

    @Transactional
    public UserDto updateProfile(User admin, UpdateProfileRequest request) {
        return authService.updateProfile(admin, request);
    }

    // ----- helpers -----

    private AdminUserDto toAdminUserDto(User user) {
        long vehicleCount = user.getRole() == Role.CUSTOMER ? vehicleRepository.countByCustomerId(user.getId()) : 0;
        long requestCount = requestRepository.findByCustomerIdOrderByCreatedAtDesc(user.getId()).size();
        if (user.getRole() == Role.PROVIDER) {
            requestCount = requestRepository.findByProviderIdOrderByCreatedAtDesc(user.getId()).size();
        }
        ProviderProfile profile = user.getRole() == Role.PROVIDER
                ? providerProfileRepository.findByUserId(user.getId()).orElse(null) : null;
        ProviderAvailability availability = user.getRole() == Role.PROVIDER
                ? availabilityRepository.findByUserId(user.getId()).orElse(null) : null;
        return new AdminUserDto(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRole().name(), user.isActive(), user.getCreatedAt(), vehicleCount, requestCount,
                profile == null ? null : profile.getRating(),
                availability == null ? null : availability.isOnline(),
                profile == null ? null : profile.getSkills(),
                profile == null ? null : profile.isVerified());
    }
}
