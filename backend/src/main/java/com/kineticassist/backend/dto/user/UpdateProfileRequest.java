package com.kineticassist.backend.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "phone must contain 7-20 digits, spaces, + or -") String phone
) {
}
