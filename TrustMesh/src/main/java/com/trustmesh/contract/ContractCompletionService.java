package com.trustmesh.contract;

import org.springframework.stereotype.Service;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.InvoiceStatus;
import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.milestone.MilestoneRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ContractCompletionService {

    private final MilestoneRepository milestoneRepository;
    private final ActivityLogService activityLogService;

    public void evaluate(Contract contract) {
        if (contract.getStatus() != ContractStatus.ACTIVE) {
            return;
        }

        Long contractId = contract.getContractId();
        long totalMilestones = milestoneRepository.countByContract_ContractId(contractId);
        long unsettledMilestones = milestoneRepository.countNotSettled(
                contractId, MilestoneStatus.APPROVED, InvoiceStatus.PAID);

        if (totalMilestones > 0 && unsettledMilestones == 0) {
            contract.setStatus(ContractStatus.COMPLETED);
            activityLogService.log(contract, ActorType.SYSTEM, null, ActivityAction.CONTRACT_COMPLETED);
        }
    }
}