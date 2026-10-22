package com.trustmesh.client.dto;

public record ClientProfileResponse(
        Long clientId,
        String name,
        String email,
        String companyName,
        String tmCode
) {}