package com.trustmesh.milestone;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.common.security.AuthUser;
import com.trustmesh.milestone.dto.MilestoneResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MilestoneController {

    private final MilestoneService milestoneService;

    @PostMapping("/milestones/{id}/submit")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<MilestoneResponse> submit(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(milestoneService.submit(id, actor));
    }

    @PostMapping("/milestones/{id}/approve")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<MilestoneResponse> approve(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(milestoneService.approve(id, actor));
    }

    @GetMapping("/contracts/{contractId}/milestones")
    public ResponseEntity<List<MilestoneResponse>> getByContract(
            @PathVariable Long contractId,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(milestoneService.getByContract(contractId, actor));
    }
}
