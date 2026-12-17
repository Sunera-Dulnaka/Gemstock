package com.gemstock.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gemstock.auth.AuthDtos.AuthResponse;
import com.gemstock.auth.AuthDtos.ChangePasswordRequest;
import com.gemstock.auth.AuthDtos.LoginRequest;
import com.gemstock.auth.AuthDtos.RegisterRequest;
import com.gemstock.auth.AuthDtos.SellerResponse;
import com.gemstock.auth.AuthDtos.UpdateProfileRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public SellerResponse me(@AuthenticationPrincipal CurrentSeller seller) {
        return authService.me(seller);
    }

    @PutMapping("/me")
    public SellerResponse updateProfile(@AuthenticationPrincipal CurrentSeller seller,
                                        @Valid @RequestBody UpdateProfileRequest request) {
        return authService.updateProfile(seller, request);
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal CurrentSeller seller,
                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(seller, request);
    }
}
