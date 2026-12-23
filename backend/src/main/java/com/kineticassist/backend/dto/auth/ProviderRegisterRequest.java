package com.kineticassist.backend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProviderRegisterRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "phone must contain 7-20 digits, spaces, + or -") String phone,
        @NotBlank @Size(min = 8, max = 72) String password,
        @Size(max = 300) String skills,
        @Size(max = 500) String bio
) {
}
