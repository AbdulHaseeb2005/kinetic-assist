package com.kineticassist.backend.dto.auth;

import com.kineticassist.backend.dto.user.UserDto;

public record LoginResponse(String token, String role, UserDto user) {
}
