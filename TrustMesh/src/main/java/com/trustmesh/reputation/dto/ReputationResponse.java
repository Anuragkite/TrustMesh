package com.trustmesh.reputation.dto;

import java.util.List;

import com.trustmesh.common.enums.RiskLevel;

public record ReputationResponse(
        String tmCode,
        String clientName,
        String companyName,
        Long verifiedContracts,
        Double onTimePaymentRate,
        Double avgPaymentDelayDays,
        Long pendingOutcomes,
        Long disputedOutcomes,
        RiskLevel riskLevel,
        List<String> riskReasons
) {}