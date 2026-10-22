package com.trustmesh.freelancer.dto;

public record FreelancerProfileResponse(
        Long freelancerId,
        String name,
        String email,
        String skills
) {}