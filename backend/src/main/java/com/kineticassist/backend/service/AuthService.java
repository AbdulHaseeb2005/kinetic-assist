package com.kineticassist.backend.service;

import com.kineticassist.backend.dto.auth.LoginRequest;
import com.kineticassist.backend.dto.auth.LoginResponse;
import com.kineticassist.backend.dto.auth.RegisterRequest;
import com.kineticassist.backend.dto.user.UpdateProfileRequest;
import com.kineticassist.backend.dto.user.UserDto;
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.Role;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.exception.ForbiddenException;
import com.kineticassist.backend.repository.UserRepository;
import com.kineticassist.backend.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, DtoMapper mapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.fullName().trim(), email, request.phone().trim(),
                passwordEncoder.encode(request.password()), Role.CUSTOMER);
        userRepository.save(user);
        log.info("Registered customer {}", email);
        return new LoginResponse(jwtService.generateToken(user), Role.CUSTOMER.name(), mapper.toUserDto(user));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request, Role expectedRole) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ForbiddenException("Invalid email or password"));
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been suspended");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ForbiddenException("Invalid email or password");
        }
        if (expectedRole != null && user.getRole() != expectedRole) {
            throw new ForbiddenException("This login is only for " + expectedRole.name().toLowerCase() + " accounts");
        }
        return new LoginResponse(jwtService.generateToken(user), user.getRole().name(), mapper.toUserDto(user));
    }

    @Transactional(readOnly = true)
    public UserDto me(User user) {
        return mapper.toUserDto(user);
    }

    @Transactional
    public UserDto updateProfile(User user, UpdateProfileRequest request) {
        user.setFullName(request.fullName().trim());
        if (request.phone() != null) {
            user.setPhone(request.phone().trim());
        }
        userRepository.save(user);
        return mapper.toUserDto(user);
    }
}
