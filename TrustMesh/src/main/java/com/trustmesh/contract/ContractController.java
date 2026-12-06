package com.trustmesh.contract;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.OutcomeStatus;
import com.trustmesh.common.enums.ValidationStatus;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.contract.dto.ContractDtos;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/contracts")
@RequiredArgsConstructor
public class ContractController {

    private final ContractService contractService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ContractDtos.ContractDetailResponse> create(
            @Valid @RequestBody ContractDtos.CreateContractRequest req,
            @AuthenticationPrincipal AuthUser actor) {
        ContractDtos.ContractDetailResponse res = contractService.create(req, actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping
    public ResponseEntity<Page<ContractDtos.ContractSummaryResponse>> listVisible(
            @RequestParam(required = false) ContractStatus status,
            @RequestParam(required = false) OutcomeStatus outcome,
            @AuthenticationPrincipal AuthUser actor,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(contractService.getVisibleContracts(status, outcome, actor, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContractDtos.ContractDetailResponse> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(contractService.getById(id, actor));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ContractDtos.ContractDetailResponse> accept(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(contractService.accept(id, actor));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<Void> reject(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.reject(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.cancel(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/testing-status")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Void> updateTestingStatus(
            @PathVariable Long id,
            @RequestParam ValidationStatus status,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.changeTestingStatus(id, status, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/production-status")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Void> updateProductionStatus(
            @PathVariable Long id,
            @RequestParam ValidationStatus status,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.changeProductionStatus(id, status, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/outcome/submit")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<Void> submitOutcome(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.submitOutcome(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/outcome/confirm")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Void> confirmOutcome(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.confirmOutcome(id, actor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/outcome/dispute")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Void> disputeOutcome(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        contractService.disputeOutcome(id, actor);
        return ResponseEntity.noContent().build();
    }
}
