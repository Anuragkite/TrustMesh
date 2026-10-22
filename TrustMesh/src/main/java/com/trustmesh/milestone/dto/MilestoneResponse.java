package com.trustmesh.milestone.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.milestone.Milestone;

public record MilestoneResponse(
        Long milestoneId,
        Long contractId,
        String title,
        LocalDate dueDate,
        BigDecimal amount,
        MilestoneStatus status
) {
    public static MilestoneResponse from(Milestone m) {
        return new MilestoneResponse(
                m.getMilestoneId(),
                m.getContract().getContractId(),
                m.getTitle(),
                m.getDueDate(),
                m.getAmount(),
                m.getStatus()
        );
    }
}