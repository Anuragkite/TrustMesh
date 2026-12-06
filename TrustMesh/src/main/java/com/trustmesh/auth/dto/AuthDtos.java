package com.trustmesh.auth.dto;

import com.trustmesh.common.enums.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterClientRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @Size(max = 160) String companyName
    ) {}

    public record RegisterFreelancerRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            String skills
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            @NotNull Role role
    ) {}

    public record ClientAuthResponse(Long clientId, String tmCode, String token) {}
    public record FreelancerAuthResponse(Long freelancerId, String tmCode, String token) {}
    public record LoginResponse(String token, Role role, Long userId) {}
}