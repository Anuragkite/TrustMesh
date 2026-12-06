package com.trustmesh.collaboration;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.exception.ForbiddenException;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.contract.Contract;
import com.trustmesh.contract.ContractAccess;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.freelancer.FreelancerRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/contracts/{contractId}/collaborators")
@RequiredArgsConstructor
public class CollaborationController {

    private final ContractRepository contractRepository;
    private final FreelancerRepository freelancerRepository;
    private final ContractCollaboratorRepository collaboratorRepository;
    private final ContractAccess contractAccess;

    public record InviteRequest(@NotBlank @Pattern(regexp = "^TM-[0-9]{8}$") String freelancerTmCode) {}

    public record CollaboratorResponse(Long id, Long contractId, String freelancerTmCode, String freelancerName, ContractCollaborator.Status status) {
        static CollaboratorResponse from(ContractCollaborator c) {
            return new CollaboratorResponse(
                    c.getId(),
                    c.getContract().getContractId(),
                    c.getCollaborator().getTmCode(),
                    c.getCollaborator().getName(),
                    c.getStatus()
            );
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('FREELANCER')")
    @Transactional
    public ResponseEntity<CollaboratorResponse> invite(
            @PathVariable Long contractId,
            @Valid @RequestBody InviteRequest req,
            @AuthenticationPrincipal AuthUser actor) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireFreelancer(contract, actor);
        contract.requireActive();

        Freelancer requester = freelancerRepository.findById(actor.id())
                .orElseThrow(() -> new NotFoundException("Freelancer not found"));
        Freelancer collaborator = freelancerRepository.findByTmCode(req.freelancerTmCode())
                .orElseThrow(() -> new NotFoundException("Freelancer not found with TM code: " + req.freelancerTmCode()));

        if (collaborator.getFreelancerId().equals(actor.id())) {
            throw new BusinessRuleException("Cannot invite yourself as collaborator");
        }
        if (collaboratorRepository.findByContractContractIdAndCollaboratorFreelancerId(contractId, collaborator.getFreelancerId()).isPresent()) {
            throw new BusinessRuleException("Collaborator already invited");
        }

        ContractCollaborator cc = new ContractCollaborator();
        cc.setContract(contract);
        cc.setRequester(requester);
        cc.setCollaborator(collaborator);
        cc.setStatus(ContractCollaborator.Status.PENDING);
        collaboratorRepository.save(cc);

        return ResponseEntity.status(HttpStatus.CREATED).body(CollaboratorResponse.from(cc));
    }

    @PostMapping("/{collabId}/accept")
    @PreAuthorize("hasRole('FREELANCER')")
    @Transactional
    public ResponseEntity<CollaboratorResponse> accept(
            @PathVariable Long contractId,
            @PathVariable Long collabId,
            @AuthenticationPrincipal AuthUser actor) {
        ContractCollaborator cc = collaboratorRepository.findById(collabId)
                .orElseThrow(() -> new NotFoundException("Collaboration request not found"));
        if (!cc.getContract().getContractId().equals(contractId)) {
            throw new NotFoundException("Collaboration request not found for contract");
        }
        if (!cc.getCollaborator().getFreelancerId().equals(actor.id())) {
            throw new ForbiddenException("Only the invited freelancer can accept");
        }
        if (cc.getStatus() != ContractCollaborator.Status.PENDING) {
            throw new BusinessRuleException("Collaboration request is not pending");
        }
        cc.setStatus(ContractCollaborator.Status.ACCEPTED);
        return ResponseEntity.ok(CollaboratorResponse.from(cc));
    }

    @PostMapping("/{collabId}/reject")
    @PreAuthorize("hasRole('FREELANCER')")
    @Transactional
    public ResponseEntity<Void> reject(
            @PathVariable Long contractId,
            @PathVariable Long collabId,
            @AuthenticationPrincipal AuthUser actor) {
        ContractCollaborator cc = collaboratorRepository.findById(collabId)
                .orElseThrow(() -> new NotFoundException("Collaboration request not found"));
        if (!cc.getContract().getContractId().equals(contractId)) {
            throw new NotFoundException("Collaboration request not found for contract");
        }
        if (!cc.getCollaborator().getFreelancerId().equals(actor.id())) {
            throw new ForbiddenException("Only the invited freelancer can reject");
        }
        if (cc.getStatus() != ContractCollaborator.Status.PENDING) {
            throw new BusinessRuleException("Collaboration request is not pending");
        }
        cc.setStatus(ContractCollaborator.Status.REJECTED);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<CollaboratorResponse>> list(
            @PathVariable Long contractId,
            @AuthenticationPrincipal AuthUser actor) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireParticipant(contract, actor);
        return ResponseEntity.ok(collaboratorRepository.findByContractContractId(contractId)
                .stream().map(CollaboratorResponse::from).toList());
    }
}
