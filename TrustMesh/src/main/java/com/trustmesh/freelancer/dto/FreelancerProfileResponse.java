package com.trustmesh.freelancer.dto;

public record FreelancerProfileResponse(
        Long freelancerId,
        String tmCode,
        String name,
        String email,
        String skills
) {}