package com.kineticassist.backend.service;

import com.kineticassist.backend.dto.dashboard.CustomerDashboardDto;
import com.kineticassist.backend.dto.payment.PaymentDto;
import com.kineticassist.backend.dto.request.CreateServiceRequestDto;
import com.kineticassist.backend.dto.request.ServiceRequestDto;
import com.kineticassist.backend.dto.review.ReviewDto;
import com.kineticassist.backend.dto.review.ReviewRequest;
import com.kineticassist.backend.dto.user.UpdateProfileRequest;
import com.kineticassist.backend.dto.user.UserDto;
import com.kineticassist.backend.dto.vehicle.VehicleDto;
import com.kineticassist.backend.dto.vehicle.VehicleRequest;
import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.PaymentMethod;
import com.kineticassist.backend.enums.PaymentStatus;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.exception.BadRequestException;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.exception.NotFoundException;
import com.kineticassist.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class CustomerService {

    private static final int MAX_IMAGE_CHARS = 1_500_000; // roughly 1 MB of decoded data

    private final VehicleRepository vehicleRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ServiceRequestRepository requestRepository;
    private final RequestStatusHistoryRepository historyRepository;
    private final ReviewRepository reviewRepository;
    private final PaymentRepository paymentRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final DtoMapper mapper;
    private final RequestStatusService requestStatusService;
    private final PaymentService paymentService;

    public CustomerService(VehicleRepository vehicleRepository,
                           ServiceCategoryRepository categoryRepository,
                           ServiceRequestRepository requestRepository,
                           RequestStatusHistoryRepository historyRepository,
                           ReviewRepository reviewRepository,
                           PaymentRepository paymentRepository,
                           ProviderProfileRepository providerProfileRepository,
                           ProviderServiceRepository providerServiceRepository,
                           UserRepository userRepository,
                           AuthService authService,
                           DtoMapper mapper,
                           RequestStatusService requestStatusService,
                           PaymentService paymentService) {
        this.vehicleRepository = vehicleRepository;
        this.categoryRepository = categoryRepository;
        this.requestRepository = requestRepository;
        this.historyRepository = historyRepository;
        this.reviewRepository = reviewRepository;
        this.paymentRepository = paymentRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.userRepository = userRepository;
        this.authService = authService;
        this.mapper = mapper;
        this.requestStatusService = requestStatusService;
        this.paymentService = paymentService;
    }

    // ----- profile -----

    public UserDto getProfile(User customer) {
        return mapper.toUserDto(customer);
    }

    @Transactional
    public UserDto updateProfile(User customer, UpdateProfileRequest request) {
        return authService.updateProfile(customer, request);
    }

    // ----- vehicles -----

    @Transactional(readOnly = true)
    public List<VehicleDto> listVehicles(User customer) {
        return vehicleRepository.findByCustomerIdOrderByIsDefaultDescIdAsc(customer.getId())
                .stream().map(mapper::toVehicleDto).toList();
    }

    @Transactional
    public VehicleDto addVehicle(User customer, VehicleRequest request) {
        String plate = request.plateNumber().trim().toUpperCase();
        if (vehicleRepository.existsByPlateNumberIgnoreCase(plate)) {
            throw new ConflictException("A vehicle with plate " + plate + " already exists");
        }
        List<Vehicle> existing = vehicleRepository.findByCustomerIdAndIsDefaultTrue(customer.getId());
        boolean firstVehicle = vehicleRepository.countByCustomerId(customer.getId()) == 0;
        boolean makeDefault = firstVehicle || (request.isDefault() != null && request.isDefault());

        if (makeDefault) {
            existing.forEach(v -> v.setDefault(false));
            vehicleRepository.saveAll(existing);
        }

        Vehicle vehicle = new Vehicle(customer, request.make().trim(), request.model().trim(),
                request.year(), plate, request.color(), makeDefault);
        return mapper.toVehicleDto(vehicleRepository.save(vehicle));
    }

    @Transactional
    public VehicleDto updateVehicle(User customer, Long vehicleId, VehicleRequest request) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customer.getId())
                .orElseThrow(() -> new NotFoundException("Vehicle not found"));

        String plate = request.plateNumber().trim().toUpperCase();
        if (!plate.equalsIgnoreCase(vehicle.getPlateNumber())
                && vehicleRepository.existsByPlateNumberIgnoreCase(plate)) {
            throw new ConflictException("A vehicle with plate " + plate + " already exists");
        }

        vehicle.setMake(request.make().trim());
        vehicle.setModel(request.model().trim());
        vehicle.setModelYear(request.year());
        vehicle.setPlateNumber(plate);
        vehicle.setColor(request.color());

        if (request.isDefault() != null && request.isDefault() && !vehicle.isDefault()) {
            List<Vehicle> defaults = vehicleRepository.findByCustomerIdAndIsDefaultTrue(customer.getId());
            defaults.forEach(v -> v.setDefault(false));
            vehicleRepository.saveAll(defaults);
            vehicle.setDefault(true);
        }

        return mapper.toVehicleDto(vehicleRepository.save(vehicle));
    }

    @Transactional
    public void deleteVehicle(User customer, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(vehicleId, customer.getId())
                .orElseThrow(() -> new NotFoundException("Vehicle not found"));
        boolean wasDefault = vehicle.isDefault();
        vehicleRepository.delete(vehicle);
        if (wasDefault) {
            vehicleRepository.findByCustomerIdOrderByIsDefaultDescIdAsc(customer.getId())
                    .stream().findFirst()
                    .ifPresent(next -> {
                        next.setDefault(true);
                        vehicleRepository.save(next);
                    });
        }
    }

    // ----- service requests -----

    @Transactional
    public ServiceRequestDto createRequest(User customer, CreateServiceRequestDto request) {
        Vehicle vehicle = vehicleRepository.findByIdAndCustomerId(request.vehicleId(), customer.getId())
                .orElseThrow(() -> new NotFoundException("Vehicle not found"));
        ServiceCategory category = categoryRepository.findById(request.serviceCategoryId())
                .orElseThrow(() -> new NotFoundException("Service category not found"));
        if (!category.isActive()) {
            throw new BadRequestException("This service is currently unavailable");
        }
        if (request.imageBase64() != null && request.imageBase64().length() > MAX_IMAGE_CHARS) {
            throw new BadRequestException("The attached photo is too large (max about 1 MB)");
        }

        ServiceRequest entity = new ServiceRequest();
        entity.setCustomer(customer);
        entity.setVehicle(vehicle);
        entity.setServiceCategory(category);
        entity.setProblemType(request.problemType());
        entity.setPaymentMethod(request.paymentMethod() == null ? PaymentMethod.CASH : request.paymentMethod());
        entity.setDescription(request.description().trim());
        entity.setLandmark(request.landmark());
        entity.setAddress(request.address());
        entity.setLatitude(request.latitude());
        entity.setLongitude(request.longitude());
        entity.setImageBase64(request.imageBase64());
        entity.setEstimatedPrice(providerServiceRepository.findMinEffectivePrice(category.getId())
                .orElse(category.getBasePrice()));
        entity.setStatus(RequestStatus.PENDING);
        entity.setCreatedAt(java.time.Instant.now());

        ServiceRequest saved = requestRepository.save(entity);
        historyRepository.save(new RequestStatusHistory(saved, RequestStatus.PENDING, customer, "Request submitted"));
        return mapper.toRequestDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestDto> listRequests(User customer, RequestStatus status) {
        List<ServiceRequest> requests = requestRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        return requests.stream()
                .filter(r -> status == null || r.getStatus() == status)
                .map(mapper::toRequestDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceRequestDto getRequest(User customer, Long requestId) {
        ServiceRequest request = requestRepository.findByIdAndCustomerId(requestId, customer.getId())
                .orElseThrow(() -> new NotFoundException("Request not found"));
        return mapper.toRequestDto(request);
    }

    @Transactional
    public ServiceRequestDto cancelRequest(User customer, Long requestId) {
        ServiceRequest request = requestRepository.findByIdAndCustomerId(requestId, customer.getId())
                .orElseThrow(() -> new NotFoundException("Request not found"));
        if (request.getStatus() == RequestStatus.CANCELLED) {
            return mapper.toRequestDto(request);
        }
        if (request.getStatus() != RequestStatus.PENDING && request.getStatus() != RequestStatus.ACCEPTED) {
            throw new ConflictException("This request can no longer be cancelled");
        }
        requestStatusService.applyTransition(request, RequestStatus.CANCELLED, customer,
                "Cancelled by customer");
        return mapper.toRequestDto(requestRepository.save(request));
    }

    @Transactional
    public ReviewDto submitReview(User customer, Long requestId, ReviewRequest reviewRequest) {
        ServiceRequest request = requestRepository.findByIdAndCustomerId(requestId, customer.getId())
                .orElseThrow(() -> new NotFoundException("Request not found"));
        if (request.getStatus() != RequestStatus.COMPLETED) {
            throw new ConflictException("You can only review completed services");
        }
        if (request.getProvider() == null) {
            throw new BadRequestException("This request has no provider to review");
        }
        if (reviewRepository.existsByRequestId(requestId)) {
            throw new ConflictException("This request has already been reviewed");
        }

        Review review = new Review(request, customer, request.getProvider(),
                reviewRequest.rating(), reviewRequest.comment(), reviewRequest.tags());
        reviewRepository.save(review);

        ProviderProfile profile = providerProfileRepository.findByUserId(request.getProvider().getId()).orElse(null);
        if (profile != null) {
            Double average = reviewRepository.averageRatingForProvider(request.getProvider().getId());
            profile.setRating(average == null ? 0.0 : Math.round(average * 10.0) / 10.0);
            providerProfileRepository.save(profile);
        }
        return mapper.toReviewDto(review);
    }

    @Transactional
    public PaymentDto payOnlineDemo(User customer, Long requestId) {
        ServiceRequest request = requestRepository.findByIdAndCustomerId(requestId, customer.getId())
                .orElseThrow(() -> new NotFoundException("Request not found"));
        Payment payment = paymentRepository.findByRequestId(requestId)
                .orElseThrow(() -> new NotFoundException("No payment exists for this request"));
        if (payment.getMethod() != PaymentMethod.ONLINE_DEMO) {
            throw new BadRequestException("This is a cash payment; the provider confirms receipt");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            return mapper.toPaymentDto(payment);
        }
        return mapper.toPaymentDto(paymentService.markPaid(payment));
    }

    @Transactional(readOnly = true)
    public CustomerDashboardDto dashboard(User customer) {
        List<ServiceRequest> all = requestRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        long completed = all.stream().filter(r -> r.getStatus() == RequestStatus.COMPLETED).count();
        ServiceRequest active = all.stream()
                .filter(r -> r.getStatus() == RequestStatus.PENDING
                        || r.getStatus() == RequestStatus.ACCEPTED
                        || r.getStatus() == RequestStatus.ON_THE_WAY
                        || r.getStatus() == RequestStatus.ARRIVED)
                .max(Comparator.comparing(ServiceRequest::getCreatedAt))
                .orElse(null);
        return new CustomerDashboardDto(all.size(), completed,
                active == null ? null : mapper.toRequestDto(active),
                all.stream().limit(5).map(mapper::toRequestDto).toList());
    }
}
