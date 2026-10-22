package com.trustmesh.reputation;

import java.util.List;

import com.trustmesh.common.enums.RiskLevel;

public interface RiskAssessor {
    RiskResult assess(ReputationStats stats);
    record RiskResult(RiskLevel level, List<String> reasons) {}
}