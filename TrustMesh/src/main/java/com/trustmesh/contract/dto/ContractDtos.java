package com.trustmesh.contract.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.common.enums.OutcomeStatus;
import com.trustmesh.common.enums.ValidationStatus;
import com.trustmesh.contract.Contract;
import com.trustmesh.milestone.Milestone;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ContractDtos {
    private ContractDtos() {}

    public record MilestoneInput(
            @NotBlank @Size(max = 200) String title,
            @NotNull LocalDate dueDate,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount
    ) {}

    public record MilestoneItemResponse(
            Long milestoneId,
            String title,
            BigDecimal amount,
            LocalDate dueDate,
            MilestoneStatus status
    ) {
        public static MilestoneItemResponse from(Milestone m) {
            return new MilestoneItemResponse(
                    m.getMilestoneId(),
                    m.getTitle(),
                    m.getAmount(),
                    m.getDueDate(),
                    m.getStatus()
            );
        }
    }

    public record CreateContractRequest(
            @NotBlank @Pattern(regexp = "^TM-[0-9]{8}$", message = "Invalid TM code format") String freelancerTmCode,
            @NotBlank @Size(max = 200) String title,
            String description,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal totalAmount,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotEmpty List<@Valid MilestoneInput> milestones
    ) {}

    public record ContractSummaryResponse(
            Long contractId,
            String title,
            BigDecimal totalAmount,
            ContractStatus status,
            OutcomeStatus outcomeStatus,
            ValidationStatus testingStatus,
            ValidationStatus productionStatus,
            LocalDate startDate,
            LocalDate endDate,
            String clientName,
            String freelancerName,
            String clientTmCode
    ) {
        public static ContractSummaryResponse from(Contract c) {
            return new ContractSummaryResponse(
                    c.getContractId(),
                    c.getTitle(),
                    c.getTotalAmount(),
                    c.getStatus(),
                    c.getOutcomeStatus(),
                    c.getTestingStatus(),
                    c.getProductionStatus(),
                    c.getStartDate(),
                    c.getEndDate(),
                    c.getClient() != null ? c.getClient().getName() : null,
                    c.getFreelancer() != null ? c.getFreelancer().getName() : null,
                    c.getClient() != null ? c.getClient().getTmCode() : null
            );
        }
    }

    public record ContractDetailResponse(
            Long contractId,
            Long clientId,
            String clientName,
            Long freelancerId,
            String freelancerName,
            String title,
            String description,
            BigDecimal totalAmount,
            ContractStatus status,
            ValidationStatus testingStatus,
            ValidationStatus productionStatus,
            OutcomeStatus outcomeStatus,
            LocalDate startDate,
            LocalDate endDate,
            List<MilestoneItemResponse> milestones
    ) {
        public static ContractDetailResponse from(Contract c) {
            List<MilestoneItemResponse> ms = c.getMilestones() == null ? List.of() :
                    c.getMilestones().stream().map(MilestoneItemResponse::from).toList();
            return new ContractDetailResponse(
                    c.getContractId(),
                    c.getClient().getClientId(),
                    c.getClient().getName(),
                    c.getFreelancer().getFreelancerId(),
                    c.getFreelancer().getName(),
                    c.getTitle(),
                    c.getDescription(),
                    c.getTotalAmount(),
                    c.getStatus(),
                    c.getTestingStatus(),
                    c.getProductionStatus(),
                    c.getOutcomeStatus(),
                    c.getStartDate(),
                    c.getEndDate(),
                    ms
            );
        }
    }
}
