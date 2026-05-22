package com.harmony.medsched.controller;

import com.harmony.medsched.dto.LoginRequest;
import com.harmony.medsched.dto.LoginResponse;
import com.harmony.medsched.dto.PatientRegisterRequest;
import com.harmony.medsched.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request.username(), request.password());
    }

    @PostMapping("/register")
    public LoginResponse register(@RequestBody @Valid PatientRegisterRequest request) {
        return authService.registerPatient(request);
    }
}
