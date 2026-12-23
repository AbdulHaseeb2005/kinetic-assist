package com.kineticassist.backend.service;

import com.kineticassist.backend.dto.auth.ForgotPasswordRequest;
import com.kineticassist.backend.dto.auth.LoginRequest;
import com.kineticassist.backend.dto.auth.LoginResponse;
import com.kineticassist.backend.dto.auth.ProviderRegisterRequest;
import com.kineticassist.backend.dto.auth.RegisterRequest;
import com.kineticassist.backend.dto.auth.ResendVerificationRequest;
import com.kineticassist.backend.dto.user.UpdateProfileRequest;
import com.kineticassist.backend.dto.user.UserDto;
import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.Role;
import com.kineticassist.backend.exception.BadRequestException;
import com.kineticassist.backend.exception.ConflictException;
import com.kineticassist.backend.exception.ForbiddenException;
import com.kineticassist.backend.repository.*;
import com.kineticassist.backend.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository, ServiceCategoryRepository categoryRepository,
                       ProviderProfileRepository providerProfileRepository,
                       ProviderAvailabilityRepository availabilityRepository,
                       ProviderServiceRepository providerServiceRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, DtoMapper mapper,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
        this.emailService = emailService;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.fullName().trim(), email, request.phone().trim(),
                passwordEncoder.encode(request.password()), Role.CUSTOMER);
        user.setEmailVerified(false);
        issueVerificationToken(user);
        userRepository.save(user);
        emailService.sendVerificationEmail(user, user.getVerificationToken());
        log.info("Registered customer {}", email);
        return new LoginResponse(jwtService.generateToken(user), Role.CUSTOMER.name(), mapper.toUserDto(user));
    }

    @Transactional
    public UserDto registerProvider(ProviderRegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User provider = new User(request.fullName().trim(), email, request.phone().trim(),
                passwordEncoder.encode(request.password()), Role.PROVIDER);
        provider.setActive(false);
        provider.setEmailVerified(false);
        issueVerificationToken(provider);
        userRepository.save(provider);
        emailService.sendVerificationEmail(provider, provider.getVerificationToken());

        String skills = request.skills() == null || request.skills().isBlank() ? null : request.skills().trim();
        String bio = request.bio() == null || request.bio().isBlank() ? null : request.bio().trim();
        ProviderProfile profile = new ProviderProfile(provider, skills, bio);
        profile.setVerified(false);
        providerProfileRepository.save(profile);

        availabilityRepository.save(new ProviderAvailability(provider));

        for (ServiceCategory category : categoryRepository.findByActiveTrueOrderByNameAsc()) {
            providerServiceRepository.save(new ProviderService(provider, category));
        }
        log.info("Registered provider {} (pending admin verification)", email);
        return mapper.toUserDto(provider);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request, Role expectedRole) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ForbiddenException("Invalid email or password"));
        if (!user.isActive()) {
            throw new ForbiddenException("This account is pending admin verification or has been suspended");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ForbiddenException("Invalid email or password");
        }
        if (!user.isEmailVerified()) {
            throw new ForbiddenException("Please verify your email address before logging in. Check your inbox for the verification link.");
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
        applyCredentials(user, request.email(), request.password(), request.currentPassword());
        userRepository.save(user);
        return mapper.toUserDto(user);
    }

    @Transactional
    public void resendVerification(ResendVerificationRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        if (user == null || user.isEmailVerified()) {
            return;
        }
        issueVerificationToken(user);
        userRepository.save(user);
        emailService.sendVerificationEmail(user, user.getVerificationToken());
    }

    @Transactional
    public boolean verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        User user = userRepository.findByVerificationToken(token.trim()).orElse(null);
        if (user == null) {
            return false;
        }
        if (user.getVerificationTokenExpiresAt() != null
                && user.getVerificationTokenExpiresAt().isBefore(Instant.now())) {
            return false;
        }
        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiresAt(null);
        userRepository.save(user);
        log.info("Verified email for {}", user.getEmail());
        return true;
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        if (user == null) {
            return;
        }
        user.setPasswordResetToken(UUID.randomUUID().toString().replace("-", ""));
        user.setPasswordResetTokenExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        userRepository.save(user);
        emailService.sendPasswordResetEmail(user, user.getPasswordResetToken());
    }

    @Transactional(readOnly = true)
    public boolean isValidResetToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        User user = userRepository.findByPasswordResetToken(token.trim()).orElse(null);
        return user != null && (user.getPasswordResetTokenExpiresAt() == null
                || !user.getPasswordResetTokenExpiresAt().isBefore(Instant.now()));
    }

    @Transactional
    public String resetPassword(String token, String newPassword, String confirmPassword) {
        if (token == null || token.isBlank()) {
            return "This reset link is invalid or has expired.";
        }
        User user = userRepository.findByPasswordResetToken(token.trim()).orElse(null);
        if (user == null) {
            return "This reset link is invalid or has expired.";
        }
        if (user.getPasswordResetTokenExpiresAt() != null
                && user.getPasswordResetTokenExpiresAt().isBefore(Instant.now())) {
            return "This reset link has expired. Please request a new one.";
        }
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 72) {
            return "Password must be between 8 and 72 characters.";
        }
        if (!newPassword.equals(confirmPassword)) {
            return "Passwords do not match.";
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiresAt(null);
        userRepository.save(user);
        log.info("Password reset for {}", user.getEmail());
        return null;
    }

    private void issueVerificationToken(User user) {
        user.setVerificationToken(UUID.randomUUID().toString().replace("-", ""));
        user.setVerificationTokenExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
    }

    public void applyCredentials(User user, String email, String password, String currentPassword) {
        if (email != null && !email.isBlank()) {
            String normalized = email.trim().toLowerCase();
            if (!normalized.equalsIgnoreCase(user.getEmail())) {
                if (userRepository.existsByEmailIgnoreCase(normalized)) {
                    throw new ConflictException("An account with this email already exists");
                }
                user.setEmail(normalized);
            }
        }
        if (password != null && !password.isBlank()) {
            if (currentPassword == null || currentPassword.isBlank()
                    || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
                throw new BadRequestException("Current password is incorrect");
            }
            user.setPasswordHash(passwordEncoder.encode(password));
        }
    }
}
