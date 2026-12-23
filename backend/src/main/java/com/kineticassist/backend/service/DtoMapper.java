package com.kineticassist.backend.service;

import com.kineticassist.backend.dto.payment.PaymentDto;
import com.kineticassist.backend.dto.review.ReviewDto;
import com.kineticassist.backend.dto.request.ContactDto;
import com.kineticassist.backend.dto.request.ServiceRequestDto;
import com.kineticassist.backend.dto.request.StatusHistoryDto;
import com.kineticassist.backend.dto.service.ProviderProfileDto;
import com.kineticassist.backend.dto.service.ProviderServiceDto;
import com.kineticassist.backend.dto.service.ServiceCategoryDto;
import com.kineticassist.backend.dto.user.UserDto;
import com.kineticassist.backend.dto.vehicle.VehicleDto;
import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.PaymentMethod;
import com.kineticassist.backend.repository.PaymentRepository;
import com.kineticassist.backend.repository.ProviderProfileRepository;
import com.kineticassist.backend.repository.RequestStatusHistoryRepository;
import com.kineticassist.backend.repository.ReviewRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Central place that converts entities to API DTOs. Controllers never return entities directly.
 */
@Component
public class DtoMapper {

    private final RequestStatusHistoryRepository historyRepository;
    private final ReviewRepository reviewRepository;
    private final PaymentRepository paymentRepository;
    private final ProviderProfileRepository providerProfileRepository;

    public DtoMapper(RequestStatusHistoryRepository historyRepository,
                     ReviewRepository reviewRepository,
                     PaymentRepository paymentRepository,
                     ProviderProfileRepository providerProfileRepository) {
        this.historyRepository = historyRepository;
        this.reviewRepository = reviewRepository;
        this.paymentRepository = paymentRepository;
        this.providerProfileRepository = providerProfileRepository;
    }

    public UserDto toUserDto(User user) {
        return new UserDto(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRole().name(), user.isActive(), user.isEmailVerified(), user.getCreatedAt());
    }

    public VehicleDto toVehicleDto(Vehicle vehicle) {
        return new VehicleDto(vehicle.getId(), vehicle.getMake(), vehicle.getModel(), vehicle.getModelYear(),
                vehicle.getPlateNumber(), vehicle.getColor(), vehicle.isDefault());
    }

    public ServiceCategoryDto toCategoryDto(ServiceCategory category) {
        return toCategoryDto(category, category.getBasePrice());
    }

    public ServiceCategoryDto toCategoryDto(ServiceCategory category, java.math.BigDecimal basePrice) {
        return new ServiceCategoryDto(category.getId(), category.getName(), category.getDescription(),
                basePrice, category.getEtaMinutes(), category.getIconKey(), category.isActive());
    }

    public ProviderServiceDto toProviderServiceDto(ProviderService providerService) {
        ServiceCategory category = providerService.getServiceCategory();
        return new ProviderServiceDto(category.getId(), category.getName(), category.getDescription(),
                category.getBasePrice(), providerService.getCustomPrice(), category.getEtaMinutes(),
                category.getIconKey(), providerService.isActive());
    }

    public PaymentDto toPaymentDto(Payment payment) {
        String notice = payment.getMethod() == PaymentMethod.ONLINE_DEMO
                ? "Demo online payment - no real payment gateway is connected."
                : "Cash payment - confirm receipt to mark it paid.";
        return new PaymentDto(payment.getId(),
                payment.getRequest() == null ? null : payment.getRequest().getId(),
                payment.getAmount(), payment.getMethod(), payment.getStatus(),
                payment.getPaidAt(), payment.getCreatedAt(), notice);
    }

    public ReviewDto toReviewDto(Review review) {
        if (review == null) {
            return null;
        }
        return new ReviewDto(review.getId(), review.getRating(), review.getComment(), review.getTags(),
                review.getCustomer().getFullName(), review.getCreatedAt());
    }

    public ServiceRequestDto toRequestDto(ServiceRequest request) {
        List<StatusHistoryDto> history = historyRepository
                .findByRequestIdOrderByCreatedAtAscIdAsc(request.getId())
                .stream()
                .map(h -> new StatusHistoryDto(h.getStatus(), h.getNote(),
                        h.getChangedBy() == null ? "System" : h.getChangedBy().getFullName(),
                        h.getCreatedAt()))
                .toList();

        Review review = reviewRepository.findByRequestId(request.getId()).orElse(null);
        Payment payment = paymentRepository.findByRequestId(request.getId()).orElse(null);

        ContactDto customer = new ContactDto(
                request.getCustomer().getId(),
                request.getCustomer().getFullName(),
                request.getCustomer().getPhone(),
                null, null,
                request.getVehicle().getMake() + " " + request.getVehicle().getModel(),
                request.getVehicle().getPlateNumber());

        ContactDto provider = null;
        if (request.getProvider() != null) {
            ProviderProfile profile = providerProfileRepository.findByUserId(request.getProvider().getId()).orElse(null);
            provider = new ContactDto(
                    request.getProvider().getId(),
                    request.getProvider().getFullName(),
                    request.getProvider().getPhone(),
                    profile == null ? null : profile.getRating(),
                    profile == null ? null : profile.getTotalJobs(),
                    null, null);
        }

        return new ServiceRequestDto(
                request.getId(),
                request.getStatus(),
                request.getProblemType(),
                request.getPaymentMethod(),
                request.getDescription(),
                request.getLandmark(),
                request.getAddress(),
                request.getLatitude(),
                request.getLongitude(),
                request.getImageBase64(),
                request.getEstimatedPrice(),
                request.getFinalPrice(),
                request.getCreatedAt(),
                request.getAcceptedAt(),
                request.getCompletedAt(),
                request.getCancelledAt(),
                customer,
                provider,
                toVehicleDto(request.getVehicle()),
                toCategoryDto(request.getServiceCategory()),
                history,
                toReviewDto(review),
                payment == null ? null : toPaymentDto(payment));
    }

    public ProviderProfileDto toProviderProfileDto(User provider,
                                                  ProviderProfile profile,
                                                  ProviderAvailability availability,
                                                  List<ProviderService> services,
                                                  long completedJobs) {
        return new ProviderProfileDto(
                profile == null ? null : profile.getId(),
                provider.getId(),
                provider.getFullName(),
                provider.getEmail(),
                provider.getPhone(),
                profile == null ? null : profile.getSkills(),
                profile == null ? null : profile.getBio(),
                profile == null ? 0.0 : profile.getRating(),
                profile == null ? 0 : profile.getTotalJobs(),
                profile != null && profile.isVerified(),
                availability != null && availability.isOnline(),
                availability == null ? null : availability.getLatitude(),
                availability == null ? null : availability.getLongitude(),
                completedJobs,
                services.stream().map(this::toProviderServiceDto).toList());
    }
}
