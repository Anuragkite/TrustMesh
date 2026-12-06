package com.trustmesh.dashboard;

import java.util.Map;

import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.alert.AlertService;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.Role;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.contract.ContractRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final ContractRepository contractRepository;
    private final AlertService alertService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getDashboard(@AuthenticationPrincipal AuthUser actor) {
        Long clientId = actor.role() == Role.CLIENT ? actor.id() : null;
        Long freelancerId = actor.role() == Role.FREELANCER ? actor.id() : null;

        long activeContracts = contractRepository.findVisible(clientId, freelancerId, ContractStatus.ACTIVE, null, Pageable.unpaged()).getTotalElements();
        long pendingContracts = contractRepository.findVisible(clientId, freelancerId, ContractStatus.PENDING_ACCEPTANCE, null, Pageable.unpaged()).getTotalElements();
        long completedContracts = contractRepository.findVisible(clientId, freelancerId, ContractStatus.COMPLETED, null, Pageable.unpaged()).getTotalElements();
        long unreadAlerts = alertService.getAlerts(true, actor, Pageable.unpaged()).getTotalElements();

        return ResponseEntity.ok(Map.of(
                "role", actor.role().name(),
                "userId", actor.id(),
                "activeContracts", activeContracts,
                "pendingAcceptanceContracts", pendingContracts,
                "completedContracts", completedContracts,
                "unreadAlerts", unreadAlerts
        ));
    }
}
