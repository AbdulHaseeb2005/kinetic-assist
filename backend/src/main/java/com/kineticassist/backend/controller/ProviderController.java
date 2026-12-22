package com.kineticassist.backend.controller;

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
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.service.ProviderOperationsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/provider")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderController {

    private final ProviderOperationsService providerService;

    public ProviderController(ProviderOperationsService providerService) {
        this.providerService = providerService;
    }

    // ----- profile / availability -----

    @GetMapping("/profile")
    public ProviderProfileDto profile(@AuthenticationPrincipal User user) {
        return providerService.getProfile(user);
    }

    @PutMapping("/profile")
    public ProviderProfileDto updateProfile(@AuthenticationPrincipal User user,
                                            @Valid @RequestBody ProviderProfileUpdateRequest request) {
        return providerService.updateProfile(user, request);
    }

    @PutMapping("/availability")
    public ProviderProfileDto availability(@AuthenticationPrincipal User user,
                                           @Valid @RequestBody AvailabilityRequest request) {
        return providerService.setAvailability(user, request);
    }

    @GetMapping("/dashboard")
    public ProviderDashboardDto dashboard(@AuthenticationPrincipal User user) {
        return providerService.dashboard(user);
    }

    // ----- offered services -----

    @GetMapping("/services")
    public List<ProviderServiceDto> services(@AuthenticationPrincipal User user) {
        return providerService.listServices(user);
    }

    @PutMapping("/services/{categoryId}")
    public ProviderServiceDto updateService(@AuthenticationPrincipal User user, @PathVariable Long categoryId,
                                            @Valid @RequestBody ProviderServiceUpdateRequest request) {
        return providerService.updateService(user, categoryId, request);
    }

    // ----- requests -----

    @GetMapping("/requests/available")
    public List<ServiceRequestDto> available(@AuthenticationPrincipal User user) {
        return providerService.availableRequests(user);
    }

    @GetMapping("/requests/assigned")
    public List<ServiceRequestDto> assigned(@AuthenticationPrincipal User user,
                                            @RequestParam(required = false) RequestStatus status) {
        return providerService.assignedRequests(user, status);
    }

    @GetMapping("/requests/{id}")
    public ServiceRequestDto request(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return providerService.getRequest(user, id);
    }

    @PostMapping("/requests/{id}/accept")
    public ServiceRequestDto accept(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return providerService.acceptRequest(user, id);
    }

    @PostMapping("/requests/{id}/reject")
    public ServiceRequestDto reject(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return providerService.rejectRequest(user, id);
    }

    @PutMapping("/requests/{id}/status")
    public ServiceRequestDto updateStatus(@AuthenticationPrincipal User user, @PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        return providerService.updateStatus(user, id, request);
    }

    @PostMapping("/requests/{id}/payment/confirm")
    public PaymentDto confirmCash(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return providerService.confirmCashPayment(user, id);
    }

    // ----- earnings -----

    @GetMapping("/earnings")
    public EarningsDto earnings(@AuthenticationPrincipal User user) {
        return providerService.earnings(user);
    }
}
