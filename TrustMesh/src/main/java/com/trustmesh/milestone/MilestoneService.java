package com.trustmesh.milestone;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.contract.Contract;
import com.trustmesh.contract.ContractAccess;
import com.trustmesh.contract.ContractCompletionService;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.evidence.EvidenceRepository;
import com.trustmesh.milestone.dto.MilestoneResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MilestoneService {

    private final MilestoneRepository milestoneRepository;
    private final ContractRepository contractRepository;
    private final ActivityLogService activityLogService;
    private final ContractCompletionService contractCompletionService;
    private final ContractAccess contractAccess;
    private final EvidenceRepository evidenceRepository;

    @Transactional
    public MilestoneResponse submit(Long milestoneId, AuthUser actor) {
        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new NotFoundException("Milestone not found"));
        Contract contract = contractRepository.findByIdForUpdate(milestone.getContract().getContractId())
                .orElseThrow(() -> new NotFoundException("Contract not found"));

        contractAccess.requireFreelancer(contract, actor);
        contract.requireActive();

        if (milestone.getStatus() != MilestoneStatus.PENDING) {
            throw new BusinessRuleException("Milestone must be PENDING to submit, current: " + milestone.getStatus());
        }
        if (!evidenceRepository.existsByMilestone_MilestoneId(milestoneId)) {
            throw new BusinessRuleException("Supporting deliverable or evidence is required before submitting a milestone");
        }

        milestone.setStatus(MilestoneStatus.SUBMITTED);
        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.MILESTONE_SUBMITTED);
        return MilestoneResponse.from(milestone);
    }

    @Transactional
    public MilestoneResponse approve(Long milestoneId, AuthUser actor) {
        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new NotFoundException("Milestone not found"));
        Contract contract = contractRepository.findByIdForUpdate(milestone.getContract().getContractId())
                .orElseThrow(() -> new NotFoundException("Contract not found"));

        contractAccess.requireClient(contract, actor);
        contract.requireActive();

        if (milestone.getStatus() != MilestoneStatus.SUBMITTED) {
            throw new BusinessRuleException("Milestone must be SUBMITTED to approve, current: " + milestone.getStatus());
        }

        milestone.setStatus(MilestoneStatus.APPROVED);
        activityLogService.log(contract, ActorType.CLIENT, actor.id(), ActivityAction.MILESTONE_APPROVED);

        contractCompletionService.evaluate(contract);
        return MilestoneResponse.from(milestone);
    }

    @Transactional(readOnly = true)
    public List<MilestoneResponse> getByContract(Long contractId, AuthUser actor) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireParticipant(contract, actor);

        return milestoneRepository.findByContract_ContractIdOrderByDueDateAsc(contractId).stream()
                .map(MilestoneResponse::from)
                .toList();
    }
}
