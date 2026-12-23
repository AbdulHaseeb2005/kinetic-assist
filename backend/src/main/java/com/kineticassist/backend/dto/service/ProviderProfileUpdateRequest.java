package com.kineticassist.backend.dto.service;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProviderProfileUpdateRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "phone must contain 7-20 digits, spaces, + or -") String phone,
        @Size(max = 300) String skills,
        @Size(max = 500) String bio,
        @Email @Size(max = 160) String email,
        @Size(min = 8, max = 72) String password,
        @Size(max = 72) String currentPassword
) {
}
