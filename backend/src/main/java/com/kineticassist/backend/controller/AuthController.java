package com.kineticassist.backend.controller;

import com.kineticassist.backend.dto.auth.ForgotPasswordRequest;
import com.kineticassist.backend.dto.auth.LoginRequest;
import com.kineticassist.backend.dto.auth.LoginResponse;
import com.kineticassist.backend.dto.auth.ProviderRegisterRequest;
import com.kineticassist.backend.dto.auth.RegisterRequest;
import com.kineticassist.backend.dto.auth.ResendVerificationRequest;
import com.kineticassist.backend.dto.user.UpdateProfileRequest;
import com.kineticassist.backend.dto.user.UserDto;
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.Role;
import com.kineticassist.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request, null);
    }

    @PostMapping("/provider/register")
    public ResponseEntity<UserDto> providerRegister(@Valid @RequestBody ProviderRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerProvider(request));
    }

    @PostMapping("/provider/login")
    public LoginResponse providerLogin(@Valid @RequestBody LoginRequest request) {
        return authService.login(request, Role.PROVIDER);
    }

    @PostMapping("/admin/login")
    public LoginResponse adminLogin(@Valid @RequestBody LoginRequest request) {
        return authService.login(request, Role.ADMIN);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/reset-password", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> resetPasswordForm(@RequestParam(required = false) String token) {
        if (!authService.isValidResetToken(token)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(verificationPage("Reset link invalid",
                    "This password reset link is invalid or has expired. Request a new one from the app."));
        }
        return ResponseEntity.ok(resetPasswordPage(token, null));
    }

    @PostMapping(value = "/reset-password",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> resetPassword(@RequestParam(required = false) String token,
                                                @RequestParam(required = false) String newPassword,
                                                @RequestParam(required = false) String confirmPassword) {
        String error = authService.resetPassword(token, newPassword, confirmPassword);
        if (error == null) {
            return ResponseEntity.ok(verificationPage("Password updated",
                    "Your password has been reset. You can now log in to the Kinetic Assist app with your new password."));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(resetPasswordPage(token, error));
    }

    private String resetPasswordPage(String token, String error) {
        String safeToken = token == null ? "" : token.replaceAll("[^a-zA-Z0-9]", "");
        String errorHtml = error == null ? ""
                : "<p style=\"color:#E5484D;font-size:14px;\">" + error + "</p>";
        return "<!doctype html><html><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<title>Reset password</title></head>"
                + "<body style=\"font-family:sans-serif;background:#F5F7FA;margin:0;padding:32px 16px;\">"
                + "<div style=\"max-width:420px;margin:0 auto;background:#fff;border-radius:16px;padding:24px;\">"
                + "<h1 style=\"color:#17181A;font-size:22px;\">Reset your password</h1>"
                + errorHtml
                + "<form method=\"post\" action=\"/api/auth/reset-password\">"
                + "<input type=\"hidden\" name=\"token\" value=\"" + safeToken + "\">"
                + "<label style=\"display:block;font-size:13px;color:#6B7280;margin-top:12px;\">New password</label>"
                + "<input type=\"password\" name=\"newPassword\" minlength=\"8\" required "
                + "style=\"width:100%;box-sizing:border-box;padding:12px;margin-top:6px;border:1px solid #E5E7EB;border-radius:12px;\">"
                + "<label style=\"display:block;font-size:13px;color:#6B7280;margin-top:12px;\">Confirm password</label>"
                + "<input type=\"password\" name=\"confirmPassword\" minlength=\"8\" required "
                + "style=\"width:100%;box-sizing:border-box;padding:12px;margin-top:6px;border:1px solid #E5E7EB;border-radius:12px;\">"
                + "<button type=\"submit\" style=\"width:100%;margin-top:18px;padding:14px;border:0;border-radius:12px;"
                + "background:#FFB400;color:#17181A;font-weight:bold;font-size:15px;\">Reset password</button>"
                + "</form></div></body></html>";
    }

    @GetMapping(value = "/verify-email", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> verifyEmail(@RequestParam String token) {
        boolean verified = authService.verifyEmail(token);
        if (verified) {
            return ResponseEntity.ok(verificationPage("Email verified",
                    "Your email address has been verified. You can now log in to the Kinetic Assist app."));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(verificationPage("Verification failed",
                "This verification link is invalid or has expired. Please register again or contact support."));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        authService.resendVerification(request);
        return ResponseEntity.ok().build();
    }

    private String verificationPage(String title, String message) {
        return "<!doctype html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" "
                + "content=\"width=device-width, initial-scale=1\"><title>" + title + "</title></head>"
                + "<body style=\"font-family:sans-serif;text-align:center;padding:48px 24px;\">"
                + "<h1 style=\"color:#17181A;\">" + title + "</h1>"
                + "<p style=\"color:#6B7280;font-size:16px;\">" + message + "</p></body></html>";
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal User user) {
        return authService.me(user);
    }

    @PutMapping("/me")
    public UserDto updateMe(@AuthenticationPrincipal User user, @Valid @RequestBody UpdateProfileRequest request) {
        return authService.updateProfile(user, request);
    }
}
