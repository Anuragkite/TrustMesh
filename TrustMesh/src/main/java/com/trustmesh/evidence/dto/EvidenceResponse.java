package com.trustmesh.evidence.dto;

import java.time.Instant;

import com.trustmesh.common.enums.EvidenceType;

public record EvidenceResponse(
        Long evidenceId,
        EvidenceType type,
        Instant createdAt,
        String downloadUrl
) {}