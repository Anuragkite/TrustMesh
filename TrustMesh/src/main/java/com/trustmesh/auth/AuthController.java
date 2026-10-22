package com.trustmesh.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.auth.dto.AuthDtos;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register-client")
    public ResponseEntity<AuthDtos.ClientAuthResponse> registerClient(
            @Valid @RequestBody AuthDtos.RegisterClientRequest req) {
        AuthDtos.ClientAuthResponse res = authService.registerClient(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/register-freelancer")
    public ResponseEntity<AuthDtos.FreelancerAuthResponse> registerFreelancer(
            @Valid @RequestBody AuthDtos.RegisterFreelancerRequest req) {
        AuthDtos.FreelancerAuthResponse res = authService.registerFreelancer(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.LoginResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest req) {
        AuthDtos.LoginResponse res = authService.login(req);
        return ResponseEntity.ok(res);
    }
}