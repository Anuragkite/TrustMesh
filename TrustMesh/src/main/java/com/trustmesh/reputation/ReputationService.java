package com.trustmesh.reputation;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.client.Client;
import com.trustmesh.client.ClientRepository;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.reputation.dto.ReputationResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReputationService {

    private final ClientRepository clientRepository;
    private final ContractRepository contractRepository;
    private final RiskAssessor riskAssessor;

    @Transactional(readOnly = true)
    public ReputationResponse lookup(String tmCode) {
        Client client = clientRepository.findByTmCode(tmCode)
                .orElseThrow(() -> new NotFoundException("Client not found with TM code: " + tmCode));

        ReputationStats stats = contractRepository.loadReputationStats(client.getClientId());
        RiskAssessor.RiskResult risk = riskAssessor.assess(stats);

        Double onTimeRate = null;
        if (stats.getPaidInvoices() != null && stats.getPaidInvoices() > 0) {
            double rate = (stats.getOnTimeInvoices() * 100.0) / stats.getPaidInvoices();
            onTimeRate = BigDecimal.valueOf(rate).setScale(1, RoundingMode.HALF_UP).doubleValue();
        }

        Double avgDelay = stats.getAvgDelayDays() != null
                ? stats.getAvgDelayDays().setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        return new ReputationResponse(
                client.getTmCode(),
                client.getName(),
                client.getCompanyName(),
                stats.getVerifiedContracts() != null ? stats.getVerifiedContracts() : 0L,
                onTimeRate,
                avgDelay,
                stats.getPendingOutcomes() != null ? stats.getPendingOutcomes() : 0L,
                stats.getDisputedOutcomes() != null ? stats.getDisputedOutcomes() : 0L,
                risk.level(),
                risk.reasons()
        );
    }
}