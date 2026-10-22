package com.trustmesh.reputation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.trustmesh.common.config.AppProperties;
import com.trustmesh.common.enums.RiskLevel;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RuleBasedRiskAssessor implements RiskAssessor {

    private final AppProperties props;

    @Override
    public RiskResult assess(ReputationStats stats) {
        var r = props.risk();
        long verified = stats.getVerifiedContracts() != null ? stats.getVerifiedContracts() : 0L;
        if (verified == 0) {
            return new RiskResult(RiskLevel.NO_HISTORY, List.of("No verified contracts yet."));
        }

        List<String> reasons = new ArrayList<>();
        RiskLevel level = RiskLevel.LOW;

        double avgDelay = stats.getAvgDelayDays() != null ? stats.getAvgDelayDays().doubleValue() : 0.0;
        long paidInvoices = stats.getPaidInvoices() != null ? stats.getPaidInvoices() : 0L;
        long onTimeInvoices = stats.getOnTimeInvoices() != null ? stats.getOnTimeInvoices() : 0L;
        Double onTimeRate = paidInvoices == 0 ? null : (onTimeInvoices * 100.0) / paidInvoices;

        if (avgDelay > r.highAvgDelayDays()) {
            level = max(level, RiskLevel.HIGH);
            reasons.add("Average payment delay is " + fmt(avgDelay) + " days (above " + r.highAvgDelayDays() + ").");
        } else if (avgDelay > r.mediumAvgDelayDays()) {
            level = max(level, RiskLevel.MEDIUM);
            reasons.add("Average payment delay is " + fmt(avgDelay) + " days (above " + r.mediumAvgDelayDays() + ").");
        }

        if (onTimeRate != null) {
            if (onTimeRate < r.highOnTimeBelowPercent()) {
                level = max(level, RiskLevel.HIGH);
                reasons.add("Only " + fmt(onTimeRate) + "% of invoices were paid on time.");
            } else if (onTimeRate < r.mediumOnTimeBelowPercent()) {
                level = max(level, RiskLevel.MEDIUM);
                reasons.add("Only " + fmt(onTimeRate) + "% of invoices were paid on time (below " + r.mediumOnTimeBelowPercent() + "%).");
            }
        }

        long pending = stats.getPendingOutcomes() != null ? stats.getPendingOutcomes() : 0L;
        long disputed = stats.getDisputedOutcomes() != null ? stats.getDisputedOutcomes() : 0L;
        long bad = pending + disputed;
        long total = verified + bad;

        if (total >= r.disputedMinContracts() && ((double) bad / total) >= r.disputedShareWarning()) {
            level = max(level, RiskLevel.MEDIUM);
            reasons.add("Many contracts are disputed or unconfirmed.");
        }

        if (reasons.isEmpty()) {
            reasons.add("Verified history shows on-time payments.");
        }

        return new RiskResult(level, reasons);
    }

    private static RiskLevel max(RiskLevel a, RiskLevel b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }

    private static String fmt(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).toPlainString();
    }
}