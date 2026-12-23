package com.kineticassist.backend.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "phone must contain 7-20 digits, spaces, + or -") String phone,
        @Email @Size(max = 160) String email,
        @Size(min = 8, max = 72) String password,
        @Size(max = 72) String currentPassword
) {
}
