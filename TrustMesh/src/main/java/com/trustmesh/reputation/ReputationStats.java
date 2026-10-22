package com.trustmesh.reputation;

import java.math.BigDecimal;

public interface ReputationStats {
    Long getVerifiedContracts();
    Long getPendingOutcomes();
    Long getDisputedOutcomes();
    Long getPaidInvoices();
    Long getOnTimeInvoices();
    BigDecimal getAvgDelayDays();
}