package com.gemstock.auth;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Please enter your name") @Size(max = 120) String name,
            @NotBlank(message = "Please enter your email") @Email(message = "Please enter a valid email") String email,
            @NotBlank(message = "Please choose a password")
            @Size(min = 8, max = 72, message = "Password must be at least 8 characters") String password,
            @Size(max = 160) String businessName,
            @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter code like USD") String currency) {
    }

    public record LoginRequest(
            @NotBlank(message = "Please enter your email") String email,
            @NotBlank(message = "Please enter your password") String password) {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Please enter your name") @Size(max = 120) String name,
            @Size(max = 160) String businessName,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter code like USD") String currency) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72, message = "Password must be at least 8 characters") String newPassword) {
    }

    public record SellerResponse(Long id, String email, String name, String businessName, String currency,
                                 Instant createdAt) {
        static SellerResponse from(Seller s) {
            return new SellerResponse(s.getId(), s.getEmail(), s.getName(), s.getBusinessName(), s.getCurrency(),
                    s.getCreatedAt());
        }
    }

    public record AuthResponse(String token, SellerResponse seller) {
    }
}
