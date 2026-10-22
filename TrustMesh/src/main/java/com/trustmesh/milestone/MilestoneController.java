package com.trustmesh.milestone;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.common.security.AuthUser;
import com.trustmesh.milestone.dto.MilestoneResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/milestones/{id}")
@RequiredArgsConstructor
public class MilestoneController {

    private final MilestoneService milestoneService;

    @PostMapping("/submit")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<MilestoneResponse> submit(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(milestoneService.submit(id, actor));
    }

    @PostMapping("/approve")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<MilestoneResponse> approve(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(milestoneService.approve(id, actor));
    }
}