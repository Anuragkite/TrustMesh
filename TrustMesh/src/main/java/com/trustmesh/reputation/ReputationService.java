package com.trustmesh.reputation;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.client.Client;
import com.trustmesh.client.ClientRepository;
import com.trustmesh.common.enums.RiskLevel;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.freelancer.FreelancerRepository;
import com.trustmesh.reputation.dto.ReputationResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReputationService {

    private final ClientRepository clientRepository;
    private final FreelancerRepository freelancerRepository;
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

        long verified = stats.getVerifiedContracts() != null ? stats.getVerifiedContracts() : 0L;
        long paid = stats.getPaidInvoices() != null ? stats.getPaidInvoices() : 0L;
        if (verified == 0L && paid == 0L) {
            return new ReputationResponse(
                    client.getTmCode(),
                    client.getName(),
                    client.getCompanyName(),
                    0L,
                    null,
                    0.0,
                    stats.getPendingOutcomes() != null ? stats.getPendingOutcomes() : 0L,
                    stats.getDisputedOutcomes() != null ? stats.getDisputedOutcomes() : 0L,
                    RiskLevel.NO_HISTORY,
                    java.util.List.of("No contract or payment history yet")
            );
        }

        return new ReputationResponse(
                client.getTmCode(),
                client.getName(),
                client.getCompanyName(),
                verified,
                onTimeRate,
                avgDelay,
                stats.getPendingOutcomes() != null ? stats.getPendingOutcomes() : 0L,
                stats.getDisputedOutcomes() != null ? stats.getDisputedOutcomes() : 0L,
                risk.level(),
                risk.reasons()
        );
    }

    @Transactional(readOnly = true)
    public ReputationResponse lookupFreelancer(Long freelancerId) {
        Freelancer freelancer = freelancerRepository.findById(freelancerId)
                .orElseThrow(() -> new NotFoundException("Freelancer not found"));
        long completed = freelancer.getContracts().stream()
                .filter(c -> c.getStatus() == com.trustmesh.common.enums.ContractStatus.COMPLETED)
                .count();
        long disputed = freelancer.getContracts().stream()
                .filter(c -> c.getOutcomeStatus() == com.trustmesh.common.enums.OutcomeStatus.DISPUTED)
                .count();
        if (completed == 0L && disputed == 0L) {
            return new ReputationResponse(
                    freelancer.getTmCode(),
                    freelancer.getName(),
                    null,
                    0L,
                    null,
                    0.0,
                    0L,
                    0L,
                    RiskLevel.NO_HISTORY,
                    java.util.List.of("No contract history yet")
            );
        }
        RiskLevel level = disputed > 0 ? RiskLevel.MEDIUM : RiskLevel.LOW;
        return new ReputationResponse(
                freelancer.getTmCode(),
                freelancer.getName(),
                null,
                completed,
                null,
                0.0,
                0L,
                disputed,
                level,
                disputed > 0 ? java.util.List.of("Has disputed contract outcomes") : java.util.List.of("Good standing")
        );
    }
}