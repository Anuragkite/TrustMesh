package com.trustmesh.freelancer;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.freelancer.dto.FreelancerProfileResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/freelancers")
@RequiredArgsConstructor
public class FreelancerController {

    private final FreelancerRepository freelancerRepository;

    @GetMapping("/me")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<FreelancerProfileResponse> getMyProfile(@AuthenticationPrincipal AuthUser actor) {
        Freelancer freelancer = freelancerRepository.findById(actor.id())
                .orElseThrow(() -> new NotFoundException("Freelancer not found"));

        return ResponseEntity.ok(new FreelancerProfileResponse(
                freelancer.getFreelancerId(),
                freelancer.getName(),
                freelancer.getEmail(),
                freelancer.getSkills()
        ));
    }
}
