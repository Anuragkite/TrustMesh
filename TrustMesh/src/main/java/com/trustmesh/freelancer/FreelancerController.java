package com.trustmesh.freelancer;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.freelancer.dto.FreelancerProfileResponse;
import com.trustmesh.reputation.ReputationService;
import com.trustmesh.reputation.dto.ReputationResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/freelancers")
@RequiredArgsConstructor
public class FreelancerController {

    private final FreelancerRepository freelancerRepository;
    private final ReputationService reputationService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<FreelancerProfileResponse> getMyProfile(@AuthenticationPrincipal AuthUser actor) {
        Freelancer freelancer = freelancerRepository.findById(actor.id())
                .orElseThrow(() -> new NotFoundException("Freelancer not found"));

        return ResponseEntity.ok(new FreelancerProfileResponse(
                freelancer.getFreelancerId(),
                freelancer.getTmCode(),
                freelancer.getName(),
                freelancer.getEmail(),
                freelancer.getSkills()
        ));
    }

    @GetMapping
    public ResponseEntity<List<FreelancerProfileResponse>> listAll(
            @RequestParam(required = false) String skill) {
        List<Freelancer> list = freelancerRepository.findAll();
        if (skill != null && !skill.isBlank()) {
            String lower = skill.toLowerCase();
            list = list.stream()
                    .filter(f -> f.getSkills() != null && f.getSkills().toLowerCase().contains(lower))
                    .toList();
        }
        return ResponseEntity.ok(list.stream()
                .map(f -> new FreelancerProfileResponse(
                        f.getFreelancerId(),
                        f.getTmCode(),
                        f.getName(),
                        f.getEmail(),
                        f.getSkills()
                )).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FreelancerProfileResponse> getById(@PathVariable Long id) {
        Freelancer freelancer = freelancerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Freelancer not found with id: " + id));

        return ResponseEntity.ok(new FreelancerProfileResponse(
                freelancer.getFreelancerId(),
                freelancer.getTmCode(),
                freelancer.getName(),
                freelancer.getEmail(),
                freelancer.getSkills()
        ));
    }

    @GetMapping("/{id}/reputation")
    public ResponseEntity<ReputationResponse> getReputation(@PathVariable Long id) {
        return ResponseEntity.ok(reputationService.lookupFreelancer(id));
    }
}
