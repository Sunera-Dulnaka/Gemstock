package com.gemstock.auth;

import java.util.Locale;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gemstock.auth.AuthDtos.AuthResponse;
import com.gemstock.auth.AuthDtos.ChangePasswordRequest;
import com.gemstock.auth.AuthDtos.LoginRequest;
import com.gemstock.auth.AuthDtos.RegisterRequest;
import com.gemstock.auth.AuthDtos.SellerResponse;
import com.gemstock.auth.AuthDtos.UpdateProfileRequest;
import com.gemstock.common.BadRequestException;
import com.gemstock.common.ConflictException;
import com.gemstock.common.NotFoundException;

@Service
public class AuthService {

    private final SellerRepository sellers;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(SellerRepository sellers, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.sellers = sellers;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (sellers.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        String currency = request.currency() == null ? "USD" : request.currency();
        Seller seller = sellers.save(new Seller(email, passwordEncoder.encode(request.password()),
                request.name().trim(), blankToNull(request.businessName()), currency));
        return new AuthResponse(jwtService.issue(seller), SellerResponse.from(seller));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Seller seller = sellers.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .filter(s -> passwordEncoder.matches(request.password(), s.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("bad credentials"));
        return new AuthResponse(jwtService.issue(seller), SellerResponse.from(seller));
    }

    @Transactional(readOnly = true)
    public SellerResponse me(CurrentSeller current) {
        return SellerResponse.from(load(current));
    }

    @Transactional
    public SellerResponse updateProfile(CurrentSeller current, UpdateProfileRequest request) {
        Seller seller = load(current);
        seller.setName(request.name().trim());
        seller.setBusinessName(blankToNull(request.businessName()));
        seller.setCurrency(request.currency());
        return SellerResponse.from(seller);
    }

    @Transactional
    public void changePassword(CurrentSeller current, ChangePasswordRequest request) {
        Seller seller = load(current);
        if (!passwordEncoder.matches(request.currentPassword(), seller.getPasswordHash())) {
            throw new BadRequestException("Your current password is not correct");
        }
        seller.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    public Seller load(CurrentSeller current) {
        return sellers.findById(current.id()).orElseThrow(() -> new NotFoundException("Account not found"));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
