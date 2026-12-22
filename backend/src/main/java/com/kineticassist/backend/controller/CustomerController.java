package com.kineticassist.backend.controller;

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
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // ----- profile -----

    @GetMapping("/profile")
    public UserDto profile(@AuthenticationPrincipal User user) {
        return customerService.getProfile(user);
    }

    @PutMapping("/profile")
    public UserDto updateProfile(@AuthenticationPrincipal User user,
                                 @Valid @RequestBody UpdateProfileRequest request) {
        return customerService.updateProfile(user, request);
    }

    // ----- vehicles -----

    @GetMapping("/vehicles")
    public List<VehicleDto> vehicles(@AuthenticationPrincipal User user) {
        return customerService.listVehicles(user);
    }

    @PostMapping("/vehicles")
    public ResponseEntity<VehicleDto> addVehicle(@AuthenticationPrincipal User user,
                                                @Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.addVehicle(user, request));
    }

    @PutMapping("/vehicles/{id}")
    public VehicleDto updateVehicle(@AuthenticationPrincipal User user, @PathVariable Long id,
                                    @Valid @RequestBody VehicleRequest request) {
        return customerService.updateVehicle(user, id, request);
    }

    @DeleteMapping("/vehicles/{id}")
    public ResponseEntity<Void> deleteVehicle(@AuthenticationPrincipal User user, @PathVariable Long id) {
        customerService.deleteVehicle(user, id);
        return ResponseEntity.noContent().build();
    }

    // ----- requests -----

    @PostMapping("/requests")
    public ResponseEntity<ServiceRequestDto> createRequest(@AuthenticationPrincipal User user,
                                                          @Valid @RequestBody CreateServiceRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.createRequest(user, request));
    }

    @GetMapping("/requests")
    public List<ServiceRequestDto> requests(@AuthenticationPrincipal User user,
                                            @RequestParam(required = false) RequestStatus status) {
        return customerService.listRequests(user, status);
    }

    @GetMapping("/requests/{id}")
    public ServiceRequestDto request(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return customerService.getRequest(user, id);
    }

    @PostMapping("/requests/{id}/cancel")
    public ServiceRequestDto cancel(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return customerService.cancelRequest(user, id);
    }

    @PostMapping("/requests/{id}/review")
    public ReviewDto review(@AuthenticationPrincipal User user, @PathVariable Long id,
                            @Valid @RequestBody ReviewRequest request) {
        return customerService.submitReview(user, id, request);
    }

    @PostMapping("/requests/{id}/payment/pay")
    public PaymentDto payDemo(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return customerService.payOnlineDemo(user, id);
    }

    @GetMapping("/dashboard")
    public CustomerDashboardDto dashboard(@AuthenticationPrincipal User user) {
        return customerService.dashboard(user);
    }
}
