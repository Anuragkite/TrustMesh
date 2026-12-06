package com.trustmesh.contract;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.alert.Alert;
import com.trustmesh.alert.AlertRepository;
import com.trustmesh.client.Client;
import com.trustmesh.client.ClientRepository;
import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.common.enums.OutcomeStatus;
import com.trustmesh.common.enums.Role;
import com.trustmesh.common.enums.ValidationStatus;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.contract.dto.ContractDtos;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.freelancer.FreelancerRepository;
import com.trustmesh.milestone.Milestone;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final ClientRepository clientRepository;
    private final FreelancerRepository freelancerRepository;
    private final AlertRepository alertRepository;
    private final ActivityLogService activityLogService;
    private final ContractAccess contractAccess;

    @Transactional
    public ContractDtos.ContractDetailResponse create(ContractDtos.CreateContractRequest req, AuthUser actor) {
        Client client = clientRepository.findById(actor.id())
                .orElseThrow(() -> new NotFoundException("Client profile not found"));
        Freelancer freelancer = freelancerRepository.findByTmCode(req.freelancerTmCode())
                .orElseThrow(() -> new NotFoundException("Freelancer not found with TM code: " + req.freelancerTmCode()));

        java.time.LocalDate today = java.time.LocalDate.now();
        if (req.startDate().isBefore(today)) {
            throw new BusinessRuleException("startDate must not be in the past");
        }
        if (req.startDate().isAfter(req.endDate())) {
            throw new BusinessRuleException("startDate must not be after endDate");
        }
        if (req.milestones() == null || req.milestones().isEmpty()) {
            throw new BusinessRuleException("At least one milestone is required");
        }

        BigDecimal sum = BigDecimal.ZERO;
        for (ContractDtos.MilestoneInput m : req.milestones()) {
            if (m.dueDate().isBefore(today)) {
                throw new BusinessRuleException("Milestone '" + m.title() + "' dueDate must not be in the past");
            }
            if (m.dueDate().isBefore(req.startDate()) || m.dueDate().isAfter(req.endDate())) {
                throw new BusinessRuleException("Milestone '" + m.title() + "' dueDate must fall between startDate and endDate");
            }
            sum = sum.add(m.amount());
        }

        if (sum.compareTo(req.totalAmount()) != 0) {
            throw new BusinessRuleException("Sum of milestone amounts (" + sum + ") must equal contract totalAmount (" + req.totalAmount() + ")");
        }

        Contract contract = new Contract();
        contract.setTitle(req.title().trim());
        contract.setDescription(req.description());
        contract.setTotalAmount(req.totalAmount().setScale(2, RoundingMode.HALF_UP));
        contract.setStartDate(req.startDate());
        contract.setEndDate(req.endDate());
        contract.setStatus(ContractStatus.PENDING_ACCEPTANCE);
        contract.setExpiresAt(java.time.Instant.now().plus(72, java.time.temporal.ChronoUnit.HOURS));
        contract.setTestingStatus(ValidationStatus.PENDING);
        contract.setProductionStatus(ValidationStatus.PENDING);
        contract.setOutcomeStatus(OutcomeStatus.NONE);

        client.addContract(contract);
        freelancer.addContract(contract);

        for (ContractDtos.MilestoneInput m : req.milestones()) {
            Milestone ms = new Milestone();
            ms.setTitle(m.title().trim());
            ms.setDueDate(m.dueDate());
            ms.setAmount(m.amount().setScale(2, RoundingMode.HALF_UP));
            ms.setStatus(MilestoneStatus.PENDING);
            contract.addMilestone(ms);
        }

        contractRepository.save(contract);
        activityLogService.log(contract, ActorType.CLIENT, actor.id(), ActivityAction.CONTRACT_CREATED);
        return ContractDtos.ContractDetailResponse.from(contract);
    }

    @Transactional
    public ContractDtos.ContractDetailResponse accept(Long id, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireFreelancer(contract, actor);
        if (contract.getStatus() != ContractStatus.PENDING_ACCEPTANCE) {
            throw new BusinessRuleException("Contract is not pending acceptance");
        }
        if (contract.getExpiresAt() != null && java.time.Instant.now().isAfter(contract.getExpiresAt())) {
            contract.setStatus(ContractStatus.EXPIRED);
            throw new BusinessRuleException("Contract proposal has expired");
        }
        contract.setStatus(ContractStatus.ACTIVE);
        contract.setAcceptedAt(java.time.Instant.now());
        return ContractDtos.ContractDetailResponse.from(contract);
    }

    @Transactional
    public void reject(Long id, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireFreelancer(contract, actor);
        if (contract.getStatus() != ContractStatus.PENDING_ACCEPTANCE) {
            throw new BusinessRuleException("Contract is not pending acceptance");
        }
        contract.setStatus(ContractStatus.REJECTED);
    }

    @Transactional(readOnly = true)
    public Page<ContractDtos.ContractSummaryResponse> getVisibleContracts(ContractStatus status, OutcomeStatus outcome, AuthUser actor, Pageable pageable) {
        Long clientId = actor.role() == Role.CLIENT ? actor.id() : null;
        Long freelancerId = actor.role() == Role.FREELANCER ? actor.id() : null;
        return contractRepository.findVisible(clientId, freelancerId, status, outcome, pageable)
                .map(ContractDtos.ContractSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public ContractDtos.ContractDetailResponse getById(Long id, AuthUser actor) {
        Contract contract = contractRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireParticipant(contract, actor);
        return ContractDtos.ContractDetailResponse.from(contract);
    }

    @Transactional
    public void cancel(Long id, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireParticipant(contract, actor);
        contract.requireActive();

        contract.setStatus(ContractStatus.CANCELLED);
        ActorType actorType = actor.role() == Role.CLIENT ? ActorType.CLIENT : ActorType.FREELANCER;
        activityLogService.log(contract, actorType, actor.id(), ActivityAction.CONTRACT_CANCELLED);
    }

    @Transactional
    public void changeTestingStatus(Long id, ValidationStatus newStatus, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireClient(contract, actor);

        if (contract.getStatus() == ContractStatus.CANCELLED) {
            throw new BusinessRuleException("Cannot update testing status on CANCELLED contract");
        }
        if (contract.getTestingStatus() == newStatus) {
            throw new BusinessRuleException("Testing status is already " + newStatus);
        }

        contract.setTestingStatus(newStatus);
        activityLogService.log(contract, ActorType.CLIENT, actor.id(), ActivityAction.TESTING_STATUS_CHANGED);

        if (newStatus == ValidationStatus.FAILED) {
            Alert alert = new Alert();
            alert.setContract(contract);
            alert.setFreelancer(contract.getFreelancer());
            alert.setMessage("Testing marked FAILED on contract #" + contract.getContractId() + " '" + contract.getTitle() + "'");
            alertRepository.save(alert);
        }
    }

    @Transactional
    public void changeProductionStatus(Long id, ValidationStatus newStatus, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireClient(contract, actor);

        if (contract.getStatus() == ContractStatus.CANCELLED) {
            throw new BusinessRuleException("Cannot update production status on CANCELLED contract");
        }
        if (contract.getProductionStatus() == newStatus) {
            throw new BusinessRuleException("Production status is already " + newStatus);
        }

        contract.setProductionStatus(newStatus);
        activityLogService.log(contract, ActorType.CLIENT, actor.id(), ActivityAction.PRODUCTION_STATUS_CHANGED);

        if (newStatus == ValidationStatus.FAILED) {
            Alert alert = new Alert();
            alert.setContract(contract);
            alert.setFreelancer(contract.getFreelancer());
            alert.setMessage("Production marked FAILED on contract #" + contract.getContractId() + " '" + contract.getTitle() + "'");
            alertRepository.save(alert);
        }
    }

    @Transactional
    public void submitOutcome(Long id, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireFreelancer(contract, actor);

        if (contract.getStatus() != ContractStatus.COMPLETED) {
            throw new BusinessRuleException("Contract must be COMPLETED to submit outcome");
        }
        if (contract.getOutcomeStatus() != OutcomeStatus.NONE) {
            throw new BusinessRuleException("Outcome status is already " + contract.getOutcomeStatus());
        }

        contract.setOutcomeStatus(OutcomeStatus.SUBMITTED);
        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.OUTCOME_SUBMITTED);
    }

    @Transactional
    public void confirmOutcome(Long id, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireClient(contract, actor);

        if (contract.getOutcomeStatus() != OutcomeStatus.SUBMITTED) {
            throw new BusinessRuleException("Outcome must be in SUBMITTED status to confirm");
        }

        contract.setOutcomeStatus(OutcomeStatus.CONFIRMED);
        activityLogService.log(contract, ActorType.CLIENT, actor.id(), ActivityAction.OUTCOME_CONFIRMED);
    }

    @Transactional
    public void disputeOutcome(Long id, AuthUser actor) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireClient(contract, actor);

        if (contract.getOutcomeStatus() != OutcomeStatus.SUBMITTED) {
            throw new BusinessRuleException("Outcome must be in SUBMITTED status to dispute");
        }

        contract.setOutcomeStatus(OutcomeStatus.DISPUTED);
        activityLogService.log(contract, ActorType.CLIENT, actor.id(), ActivityAction.OUTCOME_DISPUTED);
    }
}