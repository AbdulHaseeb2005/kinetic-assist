package com.kineticassist.backend.dto.request;

import com.kineticassist.backend.enums.RequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateStatusRequest(
        @NotNull RequestStatus status,
        @Size(max = 300) String note
) {
}
