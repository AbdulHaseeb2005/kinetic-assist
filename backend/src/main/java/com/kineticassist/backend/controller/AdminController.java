package com.kineticassist.backend.controller;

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
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.enums.Role;
import com.kineticassist.backend.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardDto dashboard() {
        return adminService.dashboard();
    }

    // ----- users -----

    @GetMapping("/users")
    public List<AdminUserDto> users(@RequestParam(required = false) Role role,
                                    @RequestParam(required = false) Boolean active,
                                    @RequestParam(required = false) String q) {
        return adminService.listUsers(role, active, q);
    }

    @PutMapping("/users/{id}/status")
    public AdminUserDto updateUserStatus(@AuthenticationPrincipal User admin, @PathVariable Long id,
                                         @Valid @RequestBody UserStatusRequest request) {
        return adminService.setUserStatus(admin, id, request);
    }

    @GetMapping("/providers")
    public List<AdminUserDto> providers(@RequestParam(required = false) Boolean online) {
        return adminService.listProviders(online);
    }

    @PostMapping("/providers")
    public ResponseEntity<AdminUserDto> createProvider(@Valid @RequestBody CreateProviderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createProvider(request));
    }

    @PostMapping("/providers/{id}/verify")
    public AdminUserDto verifyProvider(@PathVariable Long id) {
        return adminService.verifyProvider(id);
    }

    @GetMapping("/provider-profiles")
    public List<ProviderProfileDto> providerProfiles() {
        return adminService.providerProfiles();
    }

    @PutMapping("/providers/{id}/services/{categoryId}")
    public ProviderServiceDto updateProviderService(@PathVariable Long id, @PathVariable Long categoryId,
                                                     @Valid @RequestBody ProviderServiceUpdateRequest request) {
        return adminService.updateProviderService(id, categoryId, request);
    }

    // ----- services -----

    @GetMapping("/services")
    public List<ServiceCategoryDto> services() {
        return adminService.listCategories();
    }

    @PostMapping("/services")
    public ResponseEntity<ServiceCategoryDto> createService(@Valid @RequestBody ServiceCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createCategory(request));
    }

    @PutMapping("/services/{id}")
    public ServiceCategoryDto updateService(@PathVariable Long id,
                                            @Valid @RequestBody ServiceCategoryRequest request) {
        return adminService.updateCategory(id, request);
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        adminService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    // ----- requests -----

    @GetMapping("/requests")
    public List<ServiceRequestDto> requests(@RequestParam(required = false) RequestStatus status) {
        return adminService.listRequests(status);
    }

    @GetMapping("/requests/{id}")
    public ServiceRequestDto request(@PathVariable Long id) {
        return adminService.getRequest(id);
    }

    @PostMapping("/requests/{id}/assign")
    public ServiceRequestDto assign(@AuthenticationPrincipal User admin, @PathVariable Long id,
                                     @Valid @RequestBody AssignProviderRequest request) {
        return adminService.assignProvider(admin, id, request);
    }

    @PutMapping("/requests/{id}/status")
    public ServiceRequestDto updateRequestStatus(@AuthenticationPrincipal User admin, @PathVariable Long id,
                                                 @Valid @RequestBody UpdateStatusRequest request) {
        return adminService.updateRequestStatus(admin, id, request);
    }

    // ----- payments -----

    @GetMapping("/payments")
    public List<PaymentDto> payments() {
        return adminService.listPayments();
    }

    @PutMapping("/payments/{id}/status")
    public PaymentDto updatePayment(@PathVariable Long id,
                                    @Valid @RequestBody UpdatePaymentStatusRequest request) {
        return adminService.updatePaymentStatus(id, request);
    }

    // ----- profile -----

    @GetMapping("/profile")
    public UserDto profile(@AuthenticationPrincipal User admin) {
        return new UserDto(admin.getId(), admin.getFullName(), admin.getEmail(), admin.getPhone(),
                admin.getRole().name(), admin.isActive(), admin.isEmailVerified(), admin.getCreatedAt());
    }

    @PutMapping("/profile")
    public UserDto updateProfile(@AuthenticationPrincipal User admin,
                                 @Valid @RequestBody UpdateProfileRequest request) {
        return adminService.updateProfile(admin, request);
    }
}
